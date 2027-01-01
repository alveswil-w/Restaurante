package model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PedidoTest {

    @Test
    void deveCalcularTotalCorretamente() {
        Pedido pedido = new Pedido(1);
        pedido.adicionarItem(new Prato("Feijoada", 35.90, "Prato típico"));
        pedido.adicionarItem(new Prato("Refrigerante", 6.00, "Lata"));

        assertEquals(41.90, pedido.calcularTotal(), 0.01);
    }

    @Test
    void pedidoVazioDeveTerTotalZero() {
        Pedido pedido = new Pedido(1);
        assertEquals(0.0, pedido.calcularTotal(), 0.01);
    }

    @Test
    void deveIgnorarItemNulo() {
        Pedido pedido = new Pedido(1);
        pedido.adicionarItem(null);
        assertEquals(0, pedido.getItens().size());
    }

    @Test
    void deveMarcarComoPago() {
        Pedido pedido = new Pedido(1);
        assertFalse(pedido.isPago());
        pedido.pagar();
        assertTrue(pedido.isPago());
    }

    @Test
    void deveCriarPedidoComData() {
        Pedido pedido = new Pedido(1, "2025-01-01 12:30:00");
        assertEquals(1, pedido.getNumero());
        assertEquals("2025-01-01 12:30:00", pedido.getDataPedido());
    }

    @Test
    void deveDefinirDataViaSetter() {
        Pedido pedido = new Pedido(1);
        pedido.setDataPedido("2025-01-01 12:30:00");
        assertEquals("2025-01-01 12:30:00", pedido.getDataPedido());
    }

    @Test
    void dataDeveSerNulaPorPadrao() {
        Pedido pedido = new Pedido(1);
        assertNull(pedido.getDataPedido());
    }

    @Test
    void toStringDeveIncluirDataQuandoPresente() {
        Pedido pedido = new Pedido(1, "2025-01-01 12:30:00");
        pedido.adicionarItem(new Prato("Feijoada", 35.90, "Prato típico"));
        String texto = pedido.toString();
        assertTrue(texto.contains("2025-01-01 12:30:00"));
        assertTrue(texto.contains("Feijoada"));
        assertTrue(texto.contains("PENDENTE"));
    }

    @Test
    void toStringDeveIndicarPago() {
        Pedido pedido = new Pedido(1);
        pedido.adicionarItem(new Prato("Feijoada", 35.90, "Prato típico"));
        pedido.pagar();
        assertTrue(pedido.toString().contains("[PAGO]"));
    }
}
