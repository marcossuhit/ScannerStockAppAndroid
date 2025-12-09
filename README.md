# NahueApp

Aplicación Android creada con Kotlin y Jetpack Compose que permite iniciar sesión con Google y muestra un saludo personalizado al usuario autenticado. La base está pensada para evolucionar hacia funciones de lectura de códigos de barras y gestión de inventario en el futuro.

## Requisitos previos

- Android Studio Jellyfish (o superior) o Android Studio Koala Feature Drop.
- JDK 17.
- Cuenta de Google Cloud Console con un OAuth Client ID tipo "Web" para Android.
- Dispositivo o emulador con Google Play Services actualizado.

## Configuración de Google Sign-In

1. Crea un proyecto en [Google Cloud Console](https://console.cloud.google.com/).
2. Habilita **Google Sign-In** y genera un **OAuth 2.0 Client ID** de tipo Web.
3. Copia el valor de `Client ID` y reemplaza el placeholder `REEMPLAZAR_CON_CLIENT_ID` en `app/src/main/res/values/strings.xml`.
4. Descarga el archivo `google-services.json` desde Firebase Console (opcional) si deseas integrar Firebase más adelante.

> **Nota:** Para compilar desde línea de comandos sin Android Studio necesitas instalar Gradle localmente y ejecutar `gradle wrapper` para generar `gradle/wrapper/gradle-wrapper.jar` antes de usar `./gradlew`.

## Ejecución

1. Abre la carpeta `Nahue` en Android Studio.
2. Sincroniza el proyecto para que se descarguen las dependencias.
3. Ejecuta la app en un dispositivo o emulador con Google Play Services.
4. Inicia sesión con tu cuenta de Google. Al autenticarse, la pantalla mostrará un saludo de bienvenida y la opción para cerrar sesión.

## Estructura destacada

- `app/src/main/java/com/nahue/app/MainActivity.kt`: configuración de Google Sign-In y pantalla Compose.
- `app/src/main/java/com/nahue/app/AuthViewModel.kt`: gestión del estado de autenticación.
- `app/src/main/java/com/nahue/app/ui/theme/`: theming básico para Compose.

## Próximos pasos sugeridos

1. Integrar una base de datos local (Room o Realm) para almacenar artículos.
2. Añadir biblioteca de escaneo de códigos de barras (por ejemplo, ML Kit o ZXing) en una pantalla dedicada.
3. Implementar capas de dominio y repositorio para facilitar testeo y escalabilidad.
4. Agregar pruebas instrumentadas que cubran el flujo de login.
