package com.taller.proye01.servicio;

import java.util.List;
import java.util.Map;

import com.taller.proye01.model.Rol;

public interface RolService {
	public List<Rol> listar();

	public Rol buscarPorId(Integer id);

	public Rol guardar(Rol rol);

	public Rol actualizar(Integer id, Rol rol);

	public void eliminar(Integer id);

	Map<String, Object> obtenerPorId(Integer id);

	Map<String, Object> registrar(Map<String, Object> payload);

	Map<String, Object> actualizar(Integer id, Map<String, Object> payload);

	Map<String, Object> asignarModulos(Integer id, Map<String, Object> payload);

	List<Map<String, Object>> listarConModulos();

}
