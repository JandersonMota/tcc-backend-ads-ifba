package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FiltroContas;
import br.com.juridora.financeiro.dominio.modelo.TotaisEmAberto;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link ContaReceberRepositorio} (HU23). */
@Repository
class JpaContaReceberRepositorio implements ContaReceberRepositorio {

	private final SpringContaReceberRepositorio spring;

	JpaContaReceberRepositorio(SpringContaReceberRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public ContaReceber gravar(ContaReceber conta) {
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
	public Optional<ContaReceber> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<ContaReceber> buscarParaAlterar(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Page<ContaReceber> listar(FiltroContas filtro, LocalDate hoje, Pageable pagina) {
		return spring.findAll(especificacao(filtro, hoje), pagina);
	}

	@Override
	public void excluir(ContaReceber conta) {
		spring.delete(conta);
		spring.flush();
	}

	@Override
	public List<ContaReceber> gravarNovas(List<ContaReceber> contas) {
		return spring.saveAllAndFlush(contas);
	}

	@Override
	public List<ContaReceber> doParcelamento(UUID parcelamentoId) {
		return spring.findByParcelamentoIdOrderByParcela(parcelamentoId);
	}

	@Override
	public List<ContaReceber> doParcelamentoParaAlterar(UUID parcelamentoId) {
		return spring.parcelasComTravaDeEscrita(parcelamentoId);
	}

	@Override
	public void excluirTodas(List<ContaReceber> contas) {
		spring.deleteAll(contas);
		spring.flush();
	}

	@Override
	public Dinheiro somarDoHonorario(UUID honorarioId, UUID exceto) {
		return new Dinheiro(exceto == null ? spring.somarDoHonorario(honorarioId)
				: spring.somarDoHonorarioExceto(honorarioId, exceto));
	}

	@Override
	public boolean existeDoHonorario(UUID honorarioId) {
		return spring.existsByHonorarioId(honorarioId);
	}

	@Override
	public TotaisEmAberto totaisEmAberto(LocalDate hoje) {
		return TotaisDeContas.de(spring.totaisDasAbertas(hoje), spring.pagoDasAbertas(hoje));
	}

	@Override
	public List<ContaReceber> abertasVencendoAte(LocalDate ate, int limite) {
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

	private static Specification<ContaReceber> especificacao(FiltroContas filtro, LocalDate hoje) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = CondicoesDeConta.comuns(raiz, cb, filtro, hoje);
			if (filtro.clienteId() != null) {
				condicoes.add(cb.equal(raiz.get("clienteId"), filtro.clienteId()));
			}
			if (filtro.honorarioId() != null) {
				condicoes.add(cb.equal(raiz.get("honorarioId"), filtro.honorarioId()));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

}
