package br.com.juridora.documento.dominio;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência dos documentos (HU33). Tudo roda no escritório da execução (tenant do
 * token, {@code @TenantId} e RLS): documento de outro escritório não é encontrado.
 */
public interface DocumentoRepositorio {

	Documento adicionar(Documento documento);

	/** O documento, se for do dono informado. */
	Optional<Documento> buscar(TipoVinculo vinculo, UUID vinculoId, UUID id);

	/** Documentos do dono, do mais recente para o mais antigo (a ordenação pedida é ignorada). */
	Page<Documento> listar(TipoVinculo vinculo, UUID vinculoId, Pageable pagina);

	/** Todos os documentos do dono, para a exclusão em cascata. */
	List<Documento> todosDoDono(TipoVinculo vinculo, UUID vinculoId);

	void excluir(Documento documento);

	/**
	 * Espaço usado pelos documentos do escritório, em bytes, com uma trava consultiva da transação
	 * por escritório: quem anexa passa um de cada vez, e a cota não estoura (RN09).
	 */
	long espacoUsadoComTrava();

	/** Espaço usado pelos documentos do escritório, em bytes, sem trava. */
	long espacoUsado();

}
