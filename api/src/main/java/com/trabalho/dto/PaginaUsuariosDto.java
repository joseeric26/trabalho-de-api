package com.trabalho.dto;

import java.util.List;
import lombok.Data;

@Data
public class PaginaUsuariosDto {

    // Usuários retornados na página atual.
    private final List<UsuarioDto> data;

    // Totais e links de navegação que aparecem dentro de "meta" no JSON.
    private final Meta meta;

    @Data
    public static class Meta {

        // Totais calculados com os filtros aplicados.
        private final long totalItems;
        private final int itemsPerPage;
        private final int currentPage;
        private final int totalPages;

        // O controller preenche os links que se aplicam à página.
        private String first;
        private String prev;
        private String next;
        private String last;
    }
}