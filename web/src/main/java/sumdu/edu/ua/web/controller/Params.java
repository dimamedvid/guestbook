package sumdu.edu.ua.web.controller;

import sumdu.edu.ua.core.exception.ValidationException;

/** Розбір параметрів: некоректне число дає 400 через app.exception(), а не 500. */
final class Params {
  private Params() {}

  static int intParam(String value, String name, int defaultValue) {
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      throw new ValidationException(name + " must be a number");
    }
  }

  static long longParam(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new ValidationException(name + " is required");
    }
    try {
      return Long.parseLong(value.trim());
    } catch (NumberFormatException e) {
      throw new ValidationException(name + " must be a number");
    }
  }
}
