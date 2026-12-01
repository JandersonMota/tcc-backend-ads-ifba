package br.com.juridora.processo;

import java.util.List;

/**
 * Prazos e audiências do escritório para o dashboard (HU27), só dos processos ativos: os de
 * processos suspensos ou desativados ficam parados.
 *
 * @param prazosVencidos     prazos pendentes com a data final antes de hoje
 * @param prazosProximos     prazos pendentes com a data final de hoje até o fim da janela
 * @param audienciasProximas audiências agendadas de hoje até o fim da janela
 * @param proximasAudiencias as primeiras delas, da mais próxima para a mais distante
 */
public record AgendaJuridica(long prazosVencidos, long prazosProximos, long audienciasProximas,
		List<AudienciaResumo> proximasAudiencias) {
}
