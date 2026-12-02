package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.atividade.dominio.modelo.NomeDeEquipeJaUsadoException;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link EquipeRepositorio} (HU28). */
@Repository
class JpaEquipeRepositorio implements EquipeRepositorio {

	/** Índice único de nome por escritório, sem diferenciar maiúsculas (V20). */
	static final String RESTRICAO_NOME_UNICO = "ux_equipe_tenant_nome";

	private final SpringEquipeRepositorio spring;

	JpaEquipeRepositorio(SpringEquipeRepositorio spring) {
		this.spring = spring;
	}

	/** Grava já enviando ao banco, para traduzir a violação do nome único aqui. */
	@Override
	public Equipe gravar(Equipe equipe) {
		try {
			return spring.saveAndFlush(equipe);
		}
		catch (DataIntegrityViolationException excecao) {
			if (violouNomeUnico(excecao)) {
				throw new NomeDeEquipeJaUsadoException();
			}
			throw excecao;
		}
	}

	@Override
	public Optional<Equipe> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<Equipe> buscarParaAlterar(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Optional<Equipe> buscarParaVincular(UUID id) {
		return spring.buscarComTravaDeLeitura(id);
	}

	@Override
	public List<Equipe> listar() {
		return spring.findAllByOrderByNomeAscIdAsc();
	}

	@Override
	public void excluir(Equipe equipe) {
		spring.delete(equipe);
		spring.flush();
	}

	private static boolean violouNomeUnico(Throwable excecao) {
		for (Throwable causa = excecao; causa != null; causa = causa.getCause()) {
			if (causa instanceof ConstraintViolationException violacao && violacao.getConstraintName() != null
					&& violacao.getConstraintName().toLowerCase(Locale.ROOT).contains(RESTRICAO_NOME_UNICO)) {
				return true;
			}
		}
		return false;
	}

}
