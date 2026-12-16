package it.unisa.resolveIt.model.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EntityIdValidationTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 42})
    void categoriaAccettaIdNonNegativi(int id) {
        Categoria categoria = new Categoria();

        categoria.setID_C(id);
        assertEquals((long) id, categoria.getID_C());
    }

    @Test
    void categoriaRifiutaIdNegativo() {
        Categoria categoria = new Categoria();

        assertThrows(IllegalArgumentException.class, () -> categoria.setID_C(-1));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, 42L})
    void ticketAccettaIdNullENonNegativi(Long id) {
        Ticket ticket = new Ticket();

        ticket.setID_T(id);
        assertEquals(id, ticket.getID_T());
    }

    @Test
    void ticketRifiutaIdNegativo() {
        Ticket ticket = new Ticket();

        assertThrows(IllegalArgumentException.class, () -> ticket.setID_T(-1L));
    }
}