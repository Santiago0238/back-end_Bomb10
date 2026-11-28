package com.taller.proye01.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.taller.proye01.servicio.RolService;

@RestController
@RequestMapping("/api/roles")
@CrossOrigin(origins = "*")
public class RolController {

    @Autowired
    private RolService rolService;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listar() {

        return ResponseEntity.ok(
                rolService.listarConModulos()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> buscarPorId(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                rolService.obtenerPorId(id)
        );
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> guardar(
            @RequestBody Map<String, Object> payload) {

        return ResponseEntity.ok(
                rolService.registrar(payload)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> actualizar(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> payload) {

        return ResponseEntity.ok(
                rolService.actualizar(id, payload)
        );
    }

    @RequestMapping(
            value = "/{id}/modulos",
            method = {
                    RequestMethod.POST,
                    RequestMethod.PUT
            }
    )
    public ResponseEntity<Map<String, Object>> asignarModulos(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> payload) {

        return ResponseEntity.ok(
                rolService.asignarModulos(id, payload)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> eliminar(
            @PathVariable Integer id) {

        rolService.eliminar(id);

        return ResponseEntity.ok(
                Map.of(
                        "mensaje",
                        "Rol eliminado correctamente"
                )
        );
    }
}