package model;


import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PratoTest {

    @Test
    void deveCriarPratoValido() {
        Prato p = new Prato("Feijoada", 35.90, "Prato típico brasileiro");
        assertEquals("Feijoada", p.getNome());
        assertEquals(35.90, p.getPreco(), 0.01);
        assertEquals("Prato típico brasileiro", p.getDescricao());
    }

    @Test
    void deveCriarPratoComId() {
        Prato p = new Prato(1, "Picanha", 58.00, "Carne nobre grelhada");
        assertEquals(1, p.getId());
        assertEquals("Picanha", p.getNome());
    }

    @Test
    void deveRejeitarNomeVazio() {
        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class,
            () -> new Prato("", 10.0, "Descrição")
        );
        assertTrue(ex.getMessage().toLowerCase().contains("nome"));
    }

    @Test
    void deveRejeitarNomeNulo() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato(null, 10.0, "Descrição")
        );
    }

    @Test
    void deveRejeitarNomeMuitoLongo() {
        String nomeLongo = "A".repeat(101);
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato(nomeLongo, 10.0, "Descrição")
        );
    }

    @Test
    void deveRejeitarPrecoNegativo() {
        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class,
            () -> new Prato("Prato", -5.0, "Descrição")
        );
        assertTrue(ex.getMessage().toLowerCase().contains("negativo"));
    }

    @Test
    void deveRejeitarPrecoNaN() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato("Prato", Double.NaN, "Descrição")
        );
    }

    @Test
    void deveRejeitarPrecoInfinito() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato("Prato", Double.POSITIVE_INFINITY, "Descrição")
        );
    }

    @Test
    void deveRejeitarDescricaoVazia() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato("Prato", 10.0, "   ")
        );
    }

    @Test
    void deveRejeitarDescricaoNula() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato("Prato", 10.0, null)
        );
    }

    @Test
    void deveRejeitarDescricaoMuitoLonga() {
        String descLonga = "B".repeat(256);
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato("Prato", 10.0, descLonga)
        );
    }

    @Test
    void deveRejeitarIdNegativo() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new Prato(-1, "Prato", 10.0, "Descrição")
        );
    }

    @Test
    void deveApararEspacosNoNomeEDescricao() {
        Prato p = new Prato("  Feijoada  ", 35.90, "  Prato típico  ");
        assertEquals("Feijoada", p.getNome());
        assertEquals("Prato típico", p.getDescricao());
    }

    @Test
    void deveAtualizarNomeViaSetter() {
        Prato p = new Prato("Feijoada", 35.90, "Prato típico");
        p.setNome("Nova Feijoada");
        assertEquals("Nova Feijoada", p.getNome());
    }

    @Test
    void deveRejeitarNomeVazioNoSetter() {
        Prato p = new Prato("Feijoada", 35.90, "Prato típico");
        assertThrows(IllegalArgumentException.class, () -> p.setNome("   "));
    }

    @Test
    void deveAtualizarPrecoViaSetter() {
        Prato p = new Prato("Feijoada", 35.90, "Prato típico");
        p.setPreco(40.00);
        assertEquals(40.00, p.getPreco(), 0.01);
    }

    @Test
    void deveRejeitarPrecoNegativoNoSetter() {
        Prato p = new Prato("Feijoada", 35.90, "Prato típico");
        assertThrows(IllegalArgumentException.class, () -> p.setPreco(-1));
    }
}

