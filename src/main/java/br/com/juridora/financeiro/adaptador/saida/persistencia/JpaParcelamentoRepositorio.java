package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Parcelamento;
import br.com.juridora.financeiro.dominio.modelo.TipoParcelamento;
import br.com.juridora.financeiro.dominio.repositorio.ParcelamentoRepositorio;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link ParcelamentoRepositorio} (HU31). */
@Repository
class JpaParcelamentoRepositorio implements ParcelamentoRepositorio {

	private final SpringParcelamentoRepositorio spring;

	JpaParcelamentoRepositorio(SpringParcelamentoRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public Parcelamento gravar(Parcelamento parcelamento) {
		return spring.saveAndFlush(parcelamento);
	}

	@Override
	public Optional<Parcelamento> buscar(UUID id, TipoParcelamento tipo) {
		return spring.findByIdAndTipo(id, tipo);
	}

	@Override
	public Optional<Parcelamento> buscarParaAlterar(UUID id, TipoParcelamento tipo) {
		return spring.buscarComTravaDeEscrita(id, tipo);
	}

	@Override
	public void excluir(Parcelamento parcelamento) {
		spring.delete(parcelamento);
		spring.flush();
	}

}
