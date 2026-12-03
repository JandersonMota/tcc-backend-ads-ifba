package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FiltroContas;
import br.com.juridora.financeiro.dominio.modelo.TotaisEmAberto;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link ContaPagarRepositorio} (HU23). */
@Repository
class JpaContaPagarRepositorio implements ContaPagarRepositorio {

	private final SpringContaPagarRepositorio spring;

	JpaContaPagarRepositorio(SpringContaPagarRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public ContaPagar gravar(ContaPagar conta) {
		if (conta.getId() != null) {
			// Já carregada nesta transação: o flush grava as mudanças e persiste os pagamentos novos na
			// própria instância (cascade). Um merge os copiaria, e quem chamou ficaria com o pagamento sem ID.
			spring.flush();
			return conta;
		}
		// saveAndFlush: as colunas de controle (quem registrou e quando) já voltam preenchidas.
		return spring.saveAndFlush(conta);
	}

	@Override
	public Optional<ContaPagar> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<ContaPagar> buscarParaAlterar(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Page<ContaPagar> listar(FiltroContas filtro, LocalDate hoje, Pageable pagina) {
		return spring.findAll(especificacao(filtro, hoje), pagina);
	}

	@Override
	public void excluir(ContaPagar conta) {
		spring.delete(conta);
		spring.flush();
	}

	@Override
	public List<ContaPagar> gravarNovas(List<ContaPagar> contas) {
		return spring.saveAllAndFlush(contas);
	}

	@Override
	public List<ContaPagar> doParcelamento(UUID parcelamentoId) {
		return spring.findByParcelamentoIdOrderByParcela(parcelamentoId);
	}

	@Override
	public List<ContaPagar> doParcelamentoParaAlterar(UUID parcelamentoId) {
		return spring.parcelasComTravaDeEscrita(parcelamentoId);
	}

	@Override
	public void excluirTodas(List<ContaPagar> contas) {
		spring.deleteAll(contas);
		spring.flush();
	}

	@Override
	public TotaisEmAberto totaisEmAberto(LocalDate hoje) {
		return TotaisDeContas.de(spring.totaisDasAbertas(hoje), spring.pagoDasAbertas(hoje));
	}

	@Override
	public List<ContaPagar> abertasVencendoAte(LocalDate ate, int limite) {
		return spring.abertasVencendoAte(ate, PageRequest.of(0, limite));
	}

	@Override
	public Map<LocalDate, Dinheiro> emAbertoPorVencimento(LocalDate de, LocalDate ate) {
		return Somas.menos(Somas.porChave(spring.valorDasAbertasPorVencimento(de, ate)),
				Somas.porChave(spring.pagoDasAbertasPorVencimento(de, ate)));
	}

	@Override
	public Dinheiro emAbertoAntesDe(LocalDate data) {
		return Somas.valor(spring.valorDasAbertasAntesDe(data))
				.subtrair(Somas.valor(spring.pagoDasAbertasAntesDe(data)));
	}

	private static Specification<ContaPagar> especificacao(FiltroContas filtro, LocalDate hoje) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = CondicoesDeConta.comuns(raiz, cb, filtro, hoje);
			if (filtro.busca() != null) {
				String padrao = "%" + filtro.busca().toLowerCase(Locale.ROOT)
						.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
				condicoes.add(cb.or(cb.like(cb.lower(raiz.get("fornecedor")), padrao, '\\'),
						cb.like(cb.lower(raiz.get("descricao")), padrao, '\\')));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

}
