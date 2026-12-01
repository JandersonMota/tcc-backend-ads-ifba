package br.com.juridora.painel.aplicacao;

import java.time.LocalDate;
import java.util.List;

import br.com.juridora.atividade.AtividadeResumo;
import br.com.juridora.atividade.IndicadoresDeAtividades;
import br.com.juridora.financeiro.ContaPendente;
import br.com.juridora.financeiro.ResumoFinanceiro;
import br.com.juridora.processo.AgendaJuridica;
import br.com.juridora.processo.ContagemDeProcessos;

/**
 * O dashboard do escritório (HU26).
 *
 * @param hoje              o dia de hoje no fuso do escritório
 * @param prazosAte         último dia dos prazos e vencimentos próximos
 * @param clientesAtivos    clientes ativos
 * @param processos         processos por status
 * @param atividades        atividades pendentes e prazos
 * @param minhasAtividades  as primeiras pendentes do usuário
 * @param agenda            prazos e audiências dos processos ativos (HU27)
 * @param financeiro        {@code null} sem {@code FINANCEIRO_VISUALIZAR}
 */
public record DadosDoPainel(LocalDate hoje, LocalDate prazosAte, long clientesAtivos, ContagemDeProcessos processos,
		IndicadoresDeAtividades atividades, List<AtividadeResumo> minhasAtividades, AgendaJuridica agenda,
		Financeiro financeiro) {

	/**
	 * @param de     primeiro dia do período das receitas e despesas
	 * @param ate    último dia do período
	 * @param resumo receitas, despesas e saldos em aberto
	 * @param contas as primeiras contas atrasadas ou vencendo
	 */
	public record Financeiro(LocalDate de, LocalDate ate, ResumoFinanceiro resumo, List<Conta> contas) {
	}

	/** Conta atrasada ou vencendo, com o nome do cliente (conta a receber). */
	public record Conta(ContaPendente conta, String cliente) {
	}

}
