/**
 * Módulo documento: arquivos anexados a cliente, processo, atividade ou contrato (HU33, RF36).
 * API pública: os eventos publicados ({@link br.com.juridora.documento.DocumentoAnexadoEvent},
 * {@link br.com.juridora.documento.DocumentoExcluidoEvent}, com
 * {@link br.com.juridora.documento.DadosDocumento}), consumidos pela auditoria.
 * <p>
 * Os metadados ficam na tabela {@code documento}; o conteúdo, no armazenamento de arquivos (disco
 * ou S3, ADR-017), atrás da porta {@code ArmazenamentoDeArquivos}. Confere e trava o dono pelas
 * APIs do {@code cliente}, {@code processo}, {@code atividade} e {@code financeiro}, e a cota do
 * plano pela do {@code escritorio}; tira os documentos do dono excluído pelos eventos de exclusão
 * deles. Nenhum desses módulos depende dele.
 */
package br.com.juridora.documento;
