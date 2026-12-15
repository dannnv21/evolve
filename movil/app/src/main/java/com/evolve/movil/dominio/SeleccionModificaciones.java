package com.evolve.movil.dominio;

import com.evolve.movil.datos.api.modelo.PeticionBorrador;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Paso 3 (RF-08, LC-01): tipos elegidos, en el orden en que se eligen, con un detalle opcional cada uno.
 * Hace falta al menos uno para continuar. Al desmarcar un tipo se olvida su detalle.
 */
public class SeleccionModificaciones {

    private final Set<String> selected = new LinkedHashSet<>();
    private final Map<String, String> details = new HashMap<>();

    /** Marca o desmarca el tipo y devuelve si queda marcado. */
    public boolean toggle(String code) {
        if (selected.remove(code)) {
            details.remove(code);
            return false;
        }
        selected.add(code);
        return true;
    }

    public boolean isSelected(String code) {
        return selected.contains(code);
    }

    public boolean hasAny() {
        return !selected.isEmpty();
    }

    public List<String> selected() {
        return new ArrayList<>(selected);
    }

    public void setDetail(String code, String detail) {
        if (selected.contains(code)) {
            details.put(code, detail);
        }
    }

    public String detail(String code) {
        String detail = details.get(code);
        return detail == null ? "" : detail;
    }

    /** Lo que se manda a la API: un detalle vacío no se manda. */
    public List<PeticionBorrador.Modificacion> request() {
        List<PeticionBorrador.Modificacion> request = new ArrayList<>();
        for (String code : selected) {
            String detail = detail(code).trim();
            request.add(new PeticionBorrador.Modificacion(code, detail.isEmpty() ? null : detail));
        }
        return request;
    }
}
