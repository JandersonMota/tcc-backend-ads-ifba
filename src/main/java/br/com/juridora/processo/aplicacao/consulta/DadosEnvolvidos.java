package br.com.juridora.processo.aplicacao.consulta;

import java.util.List;

import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.identidade.UsuarioResumo;

/**
 * Envolvidos de um processo (HU15, RN12): clientes e advogados em ordem de nome, com o resumo
 * vindo dos módulos donos deles, e partes por polo (ativo, passivo, terceiro) e nome.
 */
public record DadosEnvolvidos(List<ClienteResumo> clientes, List<UsuarioResumo> advogados,
		List<DadosDaParte> partes) {
}
