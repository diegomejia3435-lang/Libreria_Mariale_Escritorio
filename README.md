# Librería Mariale – Aplicación de Escritorio Local

Sistema de Gestión de Ventas e Inventario para **Librería Mariale (Arequipa)** desarrollado como aplicación de escritorio 100 % local en **Java 21 (Java Swing) + Spring Boot 3.5 + Hibernate ORM (Spring Data JPA) + MySQL 8**, sin servidor web ni navegador.

---

## 1. Requisitos previos e instalaciones necesarias

Para compilar y ejecutar este proyecto en cualquier computadora, instala previamente:

1. **Java Development Kit (JDK) 21** (LTS)
   - Descarga recomendada: [Eclipse Temurin JDK 21](https://adoptium.net/temurin/releases/?version=21) o [Microsoft Build of OpenJDK 21](https://learn.microsoft.com/java/openjdk/download).
   - Durante la instalación en Windows, marca la opción **Agregar al `PATH`** y definir **`JAVA_HOME`**.
   - Verifica en terminal:
     ```bash
     java -version
     javac -version
     ```
     *(Debe mostrar versión `21.x.x`).*

2. **Apache Maven 3.9+** *(opcional si ejecutas desde IntelliJ IDEA, Eclipse o NetBeans con Maven integrado)*
   - Descarga: [Apache Maven](https://maven.apache.org/download.cgi) y agrega `bin/` a tu `PATH`.
   - Verifica en terminal:
     ```bash
     mvn -version
     ```

3. **MySQL Server 8.0+** (y opcionalmente **MySQL Workbench**)
   - Descarga: [MySQL Community Downloads](https://dev.mysql.com/downloads/installer/).
   - Asegúrate de que el servicio de MySQL esté iniciado en el puerto **`3306`** (`localhost:3306`).
   - Recuerda el usuario y contraseña configurados durante la instalación (por defecto en este proyecto: `root` / `1234`).

4. **Git**
   - Descarga: [Git](https://git-scm.com/downloads).

---

## 2. Instalación paso a paso (en una PC nueva)

### Paso 1: Clonar el repositorio
```bash
git clone https://github.com/diegomejia3435-lang/Libreria_Mariale_Escritorio.git
cd Libreria_Mariale_Escritorio
```

### Paso 2: Configurar la conexión a MySQL 8
Abre el archivo `src/main/resources/application.properties` y verifica (o ajusta) tu usuario y contraseña de MySQL:

```properties
spring.datasource.url=jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:libreria_mariale}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Lima
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:1234}
```

> **Importante:** No necesitas crear las tablas manualmente. Al arrancar por primera vez:
> - MySQL crea automáticamente la base de datos **`libreria_mariale`** (`createDatabaseIfNotExist=true`).
> - **Hibernate (`ddl-auto=update`)** crea las 6 tablas (`usuarios`, `proveedores`, `productos`, `ventas`, `detalle_ventas`, `movimientos_stock`).
> - **`DataInitializer`** inserta automáticamente los 2 usuarios, los 3 proveedores fijos, los 16 productos base y ventas de ejemplo.
> - Si prefieres revisar o crear la base de datos manualmente desde MySQL Workbench, también se incluye el script `database/libreria_mariale_mysql.sql`.

### Paso 3: Compilar y empaquetar el proyecto
Ejecuta desde la raíz del proyecto:
```bash
mvn clean package -DskipTests
```
Esto descargará las dependencias de Maven (solo la primera vez) y generará el ejecutable en:
`target/libreria-mariale-desktop-1.0.0.jar`

*(Si deseas ejecutar también las pruebas automatizadas antes de empaquetar, usa `mvn clean package`).*

### Paso 4: Ejecutar la aplicación de escritorio

Tienes **cuatro formas** de abrir la aplicación:

- **Opción A – Doble clic en Windows (recomendada, sin consola negra):**
  Haz doble clic sobre **`Abrir_Libreria_Mariale.bat`**.
- **Opción B – Desde PowerShell (pasando credenciales personalizadas de MySQL):**
  ```powershell
  .\iniciar-escritorio.ps1 -DbUser root -DbPassword TU_CLAVE_MYSQL
  ```
- **Opción C – Comando directo (Windows / Linux / macOS):**
  ```bash
  java -Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true -jar target/libreria-mariale-desktop-1.0.0.jar
  ```
- **Opción D – Desde tu IDE (IntelliJ IDEA, VS Code, Eclipse o NetBeans):**
  Abre la carpeta como proyecto Maven y ejecuta la clase principal `com.libreriamariale.LibreriaMarialeApplication`.

> **Modo respaldo sin MySQL (opcional):** Si necesitas demostrar la aplicación en una PC donde MySQL no está instalado o encendido, puedes usar el perfil integrado H2 local:
> ```bash
> java -Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true -jar target/libreria-mariale-desktop-1.0.0.jar --spring.profiles.active=h2
> ```

---

## 3. Credenciales de acceso

Al iniciar, aparecerá una breve pantalla de carga mientras conecta a MySQL 8 y luego la ventana **Iniciar sesión**:

| Rol | Usuario | Contraseña | Permisos |
| :--- | :--- | :--- | :--- |
| **Propietaria** (Beatriz) | `beatriz` | `admin` | Dashboard financiero, Catálogo de productos (CRUD), Ventas, Inventario, Reposición por proveedor, Reportes y Exportación CSV |
| **Empleado** (Jorge) | `empleado` | `ventas` | Inicio de mostrador (sin montos en `S/`), Registro rápido de ventas (Efectivo/Yape) e Inventario en modo solo lectura |

*(Las contraseñas se almacenan encriptadas con **BCrypt** en la tabla `usuarios`).*

---

## 4. Funcionalidades principales

- **Control de acceso por roles:** separación estricta entre Propietaria y Empleado desde el login.
- **Gestión de catálogo de productos:** formulario en 1 columna con código autogenerado, categoría, ubicación en tienda (`Estante A–E`), costo unitario real, precio de venta, stock mínimo y selector de los 3 proveedores fijos.
- **Búsqueda ágil y predictiva (`F2`):** filtrado instantáneo por nombre, código o categoría en *Productos*, *Ventas* e *Inventario* presionando la tecla **`F2`**.
- **Registro rápido de ventas (3 pasos):**
  - Carrito que inicia siempre vacío, controles táctiles `-` / `+` (≥ 44 px).
  - **Bloqueo preventivo sobre stock:** alerta roja en línea impidiendo vender más unidades de las existentes.
  - **Efectivo:** calculadora de vuelto automática con botones rápidos (`Exacto`, `S/ 10`, `S/ 20`, `S/ 50`, `S/ 100`).
  - **Yape:** visualización de código QR y casilla obligatoria de confirmación de recepción.
  - **Rebaja automática:** descuenta existencias en MySQL dentro de la misma transacción `@Transactional`.
- **Alertas de stock crítico (≤ 4 unidades) y reposición:** alerta destacada en Dashboard, modal directo de reposición y vista agrupada por los 3 proveedores fijos con teléfono de contacto.
- **Reportes y exportación CSV:** pestañas *Hoy*, *Esta semana* y *Este mes*, rentabilidad real (ventas – costos), cuadre de caja **Efectivo vs. Yape**, gráfico de barras semanal (Lunes–Domingo) y guardado de CSV con diálogo nativo de Windows.
- **Accesibilidad visual (WCAG AA):** barra superior permanente con **Modo Alto Contraste**, escalado de texto **`A` / `A+` / `A++`** y botón de ayuda rápida **`?`**.

---

## 5. Estructura del proyecto

```text
Libreria_Mariale_Escritorio/
├── pom.xml                           # Dependencias Maven (Java 21, Spring Boot 3.5, Hibernate, MySQL, BCrypt)
├── Abrir_Libreria_Mariale.bat        # Lanzador con doble clic para Windows (sin consola)
├── iniciar-escritorio.ps1            # Script PowerShell con parámetros de BD
├── database/
│   └── libreria_mariale_mysql.sql    # Script SQL opcional para MySQL Workbench
└── src/
    ├── main/
    │   ├── java/com/libreriamariale/
    │   │   ├── LibreriaMarialeApplication.java  # Punto de entrada + Splash Screen
    │   │   ├── config/                          # AppSecurityConfig (BCrypt) y DataInitializer
    │   │   ├── model/                           # Entidades Hibernate (Usuario, Proveedor, Producto, Venta, DetalleVenta, MovimientoStock)
    │   │   ├── repository/                      # Repositorios Spring Data JPA
    │   │   ├── service/                         # AuthService, ProductoService, VentaService, ReporteService
    │   │   ├── dto/                             # Records DTO inmutables
    │   │   ├── exception/                       # Excepciones de negocio y StockInsuficienteException
    │   │   └── ui/                              # Interfaz Java Swing (LoginFrame, MainFrame, Dashboard, Productos, Ventas, Inventario, Reportes, ThemeManager)
    │   └── resources/
    │       ├── application.properties           # Configuración MySQL 8
    │       └── application-h2.properties        # Perfil respaldo H2
    └── test/
        └── java/com/libreriamariale/
            └── LibreriaMarialeDesktopTest.java  # Pruebas de integración
```

---

## 6. Solución de problemas frecuentes

- **`Access denied for user 'root'@'localhost'`:** cambia `spring.datasource.password` en `src/main/resources/application.properties` a tu contraseña de MySQL y vuelve a compilar (`mvn clean package -DskipTests`), o pásala por `.\iniciar-escritorio.ps1 -DbPassword TU_CLAVE`.
- **`Communications link failure`:** el servicio de MySQL Server 8.0 no está iniciado. Abre *Servicios de Windows* (`services.msc`), busca **`MySQL80`** y haz clic en **Iniciar**.
- **Error de versión de Java al compilar:** verifica que `java -version` y `mvn -version` usen **JDK 21**.
- **Ventana negra en algunas laptops Windows:** usa siempre los parámetros `-Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true` (ya incluidos en `Abrir_Libreria_Mariale.bat`, `iniciar-escritorio.ps1` y en `LibreriaMarialeApplication.java`).
