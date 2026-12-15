import pytest

from app.db import get_db


def test_users_have_spanish_by_default_and_only_supported_languages(app):
    with app.app_context():
        db = get_db()
        assert db.fetch_value("SELECT idioma FROM usuarios WHERE email = 'alex@correo.test'") == "es"
        db.execute("UPDATE usuarios SET idioma = 'ca' WHERE email = 'alex@correo.test'")
        with pytest.raises(Exception):
            db.execute("UPDATE usuarios SET idioma = 'fr' WHERE email = 'alex@correo.test'")


def test_catalog_has_english_and_catalan_translations(app):
    with app.app_context():
        db = get_db()
        for entity, table in (("tipo_modificacion", "tipos_modificacion"), ("servicio", "servicios"),
                              ("categoria_pieza", "categorias_pieza")):
            total = db.fetch_value(f"SELECT COUNT(*) FROM {table}")
            for language in ("en", "ca"):
                translated = db.fetch_value(
                    "SELECT COUNT(*) FROM traducciones_catalogo WHERE entidad = %s AND idioma = %s",
                    (entity, language))
                assert translated == total, f"Faltan traducciones de {table} en {language}"
        with pytest.raises(Exception):
            db.execute("INSERT INTO traducciones_catalogo (entidad, entidad_id, idioma, nombre) "
                       "VALUES ('servicio', 1, 'es', 'Duplicado en español')")
