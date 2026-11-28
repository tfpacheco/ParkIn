
package com.parkin.app.ui.nfcEntry

import android.content.Context
import com.parkin.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.security.SecureRandom
import java.time.LocalDate

@Serializable
data class CartaoDb(
    val id: String? = null,

    @SerialName("user_id")
    val userId: String,

    @SerialName("numero_cartao")
    val numeroCartao: String,

    val estado: String = "ativo",

    @SerialName("tipo_cartao")
    val tipoCartao: String = "universal",

    @SerialName("parque_id")
    val parqueId: String? = null
)

@Serializable
data class PlanoDb(
    val id: String,
    val nome: String
)

@Serializable
data class SubscricaoDb(
    @SerialName("user_id")
    val userId: String,

    @SerialName("plano_id")
    val planoId: String,

    @SerialName("parque_id")
    val parqueId: String? = null,

    val estado: String,

    @SerialName("data_inicio")
    val dataInicio: String,

    @SerialName("data_fim")
    val dataFim: String
)

private fun gerarToken(): String {
    val bytes = ByteArray(8)
    SecureRandom().nextBytes(bytes)

    return bytes.joinToString("") {
        "%02X".format(it)
    }
}

object CartaoStore {

    private const val PREFS = "parkin_card"
    private const val KEY = "token"

    fun guardar(context: Context, token: String) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY, token)
            .apply()
    }

    fun ler(context: Context): String? {
        return context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).getString(KEY, null)
    }
}

private suspend fun obterUtilizadorId(): String {
    return supabase.auth.currentSessionOrNull()
        ?.user
        ?.id
        ?: error("Utilizador não autenticado.")
}

private suspend fun obterPlano(tipo: String): PlanoDb {

    val nomePlano = when (tipo.trim().lowercase()) {
        "universal" -> "Universal"
        "especifico" -> "ParkIn Parque"
        else -> throw Exception("Tipo de cartão inválido: $tipo")
    }

    val planos = supabase
        .from("planos")
        .select {
            filter {
                eq("nome", nomePlano)
            }
        }
        .decodeList<PlanoDb>()

    val plano = planos.firstOrNull()

    if (plano == null) {
        throw Exception(
            "Não foi encontrado o plano '$nomePlano'. Verifica os dados da tabela planos e as permissões SELECT."
        )
    }

    return plano
}

suspend fun criarCartao(
    context: Context,
    tipo: String = "universal",
    parqueId: String? = null
): Result<CartaoDb> = runCatching {

    val tipoNormalizado = tipo.trim().lowercase()

    require(
        tipoNormalizado == "universal" ||
                tipoNormalizado == "especifico"
    ) {
        "Tipo de cartão inválido."
    }

    if (tipoNormalizado == "especifico") {
        require(!parqueId.isNullOrBlank()) {
            "É necessário selecionar um parque."
        }
    }

    val userId = obterUtilizadorId()
    val plano = obterPlano(tipoNormalizado)

    val parqueSelecionado = if (tipoNormalizado == "especifico") {
        parqueId
    } else {
        null
    }

    // Procurar o cartão existente do utilizador
    val cartoesExistentes = supabase
        .from("cartoes")
        .select {
            filter {
                eq("user_id", userId)
            }
        }
        .decodeList<CartaoDb>()

    val cartaoExistente = cartoesExistentes.firstOrNull()

    val cartao: CartaoDb

    if (cartaoExistente == null) {

        // Criar cartão apenas na primeira utilização
        val novoCartao = CartaoDb(
            userId = userId,
            numeroCartao = gerarToken(),
            estado = "ativo",
            tipoCartao = tipoNormalizado,
            parqueId = parqueSelecionado
        )

        cartao = supabase
            .from("cartoes")
            .insert(novoCartao) {
                select()
            }
            .decodeSingle<CartaoDb>()

    } else {

        // Validar o cartão existente
        val estadoCartao = cartaoExistente.estado
            .trim()
            .lowercase()

        require(estadoCartao == "ativo") {
            "Estado do cartão inválido: '${cartaoExistente.estado}'."
        }

        require(
            cartaoExistente.tipoCartao.trim().lowercase() == tipoNormalizado &&
                    cartaoExistente.parqueId == parqueSelecionado
        ) {
            "Este cartão já está associado a outro plano ou parque. Para o renovar, seleciona o mesmo plano e parque."
        }

        // Reutilizar o mesmo cartão e o mesmo número
        cartao = cartaoExistente
    }

    // Procurar subscrições atualmente ativas
    val subscricoesAtivas = supabase
        .from("subscricoes")
        .select {
            filter {
                eq("user_id", userId)
                eq("estado", "ativa")
            }
        }
        .decodeList<SubscricaoDb>()

    val hoje = LocalDate.now()

    val ultimaDataFim = subscricoesAtivas
        .mapNotNull {
            runCatching {
                LocalDate.parse(it.dataFim)
            }.getOrNull()
        }
        .maxOrNull()

    // A renovação começa hoje ou no fim da subscrição atual
    val dataInicio = if (
        ultimaDataFim != null && ultimaDataFim.isAfter(hoje)
    ) {
        ultimaDataFim
    } else {
        hoje
    }

    val dataFim = dataInicio.plusMonths(1)

    // Expirar as subscrições anteriores
    if (subscricoesAtivas.isNotEmpty()) {
        supabase
            .from("subscricoes")
            .update({
                set("estado", "expirada")
            }) {
                filter {
                    eq("user_id", userId)
                    eq("estado", "ativa")
                }
            }
    }

    // Criar a nova subscrição mensal
    val novaSubscricao = SubscricaoDb(
        userId = userId,
        planoId = plano.id,
        parqueId = parqueSelecionado,
        estado = "ativa",
        dataInicio = dataInicio.toString(),
        dataFim = dataFim.toString()
    )

    supabase
        .from("subscricoes")
        .insert(novaSubscricao)

    // Guardar sempre o número do cartão reutilizado ou criado
    CartaoStore.guardar(
        context = context,
        token = cartao.numeroCartao
    )

    cartao
}

suspend fun buscarCartaoAtivo(
    context: Context
): CartaoDb? {

    val userId = obterUtilizadorId()

    val cartoes = supabase
        .from("cartoes")
        .select {
            filter {
                eq("user_id", userId)
                eq("estado", "ativo")
            }
        }
        .decodeList<CartaoDb>()

    val cartao = cartoes.firstOrNull()

    cartao?.let {
        CartaoStore.guardar(
            context,
            it.numeroCartao
        )
    }

    return cartao
}
