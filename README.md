<img src="assets/icon-192.png" width="72" height="72" alt="">

# Mis Cuentas

Control de las cuentas del mes (agua, luz y las que agregues), en el PC y en Android.

- **Web:** https://geskritch.github.io/mis-cuentas/
- **APK:** en [Releases](https://github.com/GESkritch/mis-cuentas/releases)

## Funciones
Carpetas, monto y estado de cada cuenta por mes, recordatorios configurables (en la app y, con la APK, notificación diaria cerca de las 9), tabla y gráfico del año, exportación a Excel (resumen anual, por pagar, pagos y cuentas), respaldo y modo oscuro.

## Datos y seguridad
Los datos quedan en cada aparato, sin cifrar. La sincronización es opcional: sube una copia cifrada (AES-GCM) a un repositorio privado de GitHub con un código de acceso limitado a ese repositorio. Este repositorio no contiene datos, claves ni la firma de la APK.

## Recuperar o instalar
1. Instala la APK del último release (o abre la web).
2. En **Más → PC y celular**, conecta con tu código de acceso y tu clave de cifrado.

## Desarrollo
Sin dependencias: la app es `index.html`. La APK muestra la web, así que los cambios publicados llegan solos; solo se crea una APK nueva si cambia `android/`.

`bash android/build.sh` requiere Java 17 y el SDK de Android (build-tools 35.0.0, android-35) en `~/android-tools`. Para actualizar la app ya instalada se necesitan `android/firma.jks` y `android/firma.pass`, que se guardan aparte en privado.

## Versiones
- **2.7:** al vincular un aparato se le pone nombre; para cambiarlo se pide la clave.
- **2.6:** lista de aparatos conectados (en la cuenta principal).
- **2.5:** mover gastos e ingresos entre carpetas.
- **2.4:** ingresos y saldo; sección Mensuales; lo agregado en la pantalla principal es solo de ese mes salvo que se elija repetirlo.
- **2.3:** se pueden añadir otras cuentas (por ejemplo, la de la empresa) y cambiar entre ellas.
- **2.2:** Excel con formato y varias hojas; proveedor, N° de cliente, enlace de pago y monto fijo por cuenta.
- **2.1:** una sola aplicación (sin pestañas Personal y Empresa) y sin botón de actualizar.
- **2.0:** dos espacios separados (personal y empresa), carpetas, repetición y recordatorios por cuenta, avisos en el celular, N° de factura y forma de pago.
- **1.1:** el nombre de arriba también se comparte entre aparatos.
- **1.0:** primera versión.
