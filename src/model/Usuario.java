package model;

import model.enums.RolUsuario;

/**
 * Datos de una cuenta y su rol. No contiene la contraseña ni su hash.
 */
public record Usuario(String codigo, String nombre, RolUsuario rol, String barbero, boolean activo) {}
