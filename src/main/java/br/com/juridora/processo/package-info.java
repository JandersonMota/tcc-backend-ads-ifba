/**
 * Módulo processo: processos, partes, movimentações, prazos e audiências. API pública do
 * módulo: os eventos publicados ({@code Processo*Event}, com
 * {@link br.com.juridora.processo.DadosCadastraisProcesso}, {@link br.com.juridora.processo.DadosParte} e
 * {@link br.com.juridora.processo.DadosMovimentacao})
 * e, quando outro módulo precisar consultar processos, a interface {@code ProcessoApi}.
 * <p>
 * Depende das APIs do {@code cliente} (clientes vinculados, HU15) e da {@code identidade}
 * (advogados responsáveis), e implementa a porta {@code VinculosDoCliente} do cliente (RN13).
 */
package br.com.juridora.processo;
