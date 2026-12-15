from . import calendar, dashboard, employees, me, orders, reports, services, settings, users, warehouse

BLUEPRINTS = (me.bp, dashboard.bp, orders.bp, calendar.bp, services.bp, employees.bp, warehouse.bp, users.bp,
              reports.bp, settings.bp)
