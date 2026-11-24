from django.contrib.gis.db.models import PointField


class PuntoGPSField(PointField):
    """Intercambia longitud y latitud en el orden x, y de GeoDjango."""

    def get_placeholder_sql(self, value, compiler, connection):
        if (
            connection.vendor == "mysql"
            and not connection.mysql_is_mariadb
            and getattr(value, "srid", None) == self.srid
        ):
            return "ST_GeomFromText(%s, %s, 'axis-order=long-lat')", (value, self.srid)
        return super().get_placeholder_sql(value, compiler, connection)

    def select_format(self, compiler, sql, params):
        connection = compiler.connection
        if (
            connection.vendor == "mysql"
            and not connection.mysql_is_mariadb
            and not compiler.query.subquery
        ):
            return f"ST_AsBinary({sql}, 'axis-order=long-lat')", params
        return super().select_format(compiler, sql, params)
