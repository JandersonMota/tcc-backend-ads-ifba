package br.com.juridora.auditoria.dominio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de saída de {@code registro_auditoria}. Só grava e lê: não há alteração nem exclusão
 * (RN23, garantido também no banco). Chame dentro de uma transação com o tenant definido.
 */
public interface RegistroAuditoriaRepositorio {

	/**
	 * Grava o registro no escritório da execução. O mesmo fato entregue de novo (mesma ação,
	 * entidade e instante) é ignorado, porque o evento pode ser republicado.
	 */
	void registrar(NovoRegistroAuditoria registro);

	/** Registros do escritório da execução, do mais recente para o mais antigo. */
	Page<RegistroAuditoria> consultar(FiltroAuditoria filtro, Pageable pagina);

}
