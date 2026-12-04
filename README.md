# TECHZONE

Aplicación web de comercio electrónico desarrollada con *React + Vite + Bootstrap* para el frontend y *Spring Boot 3.5.7 + Java 17 + MySQL 8* para el backend.

## Tecnologías utilizadas

### Frontend
- React
- Vite
- Bootstrap
- JavaScript
- HTML5 y CSS3

### Backend
- Java 17
- Spring Boot 3.5.7
- Spring Security
- JWT para autenticación
- BCrypt para protección de contraseñas
- Spring Data JPA
- Maven

### Base de datos e infraestructura
- MySQL 8
- Railway: alojamiento de la base de datos.
- Render: despliegue del backend.
- Vercel: despliegue del frontend.
- GitHub Actions: integración continua (CI).

## Funcionalidades principales

- Autenticación centralizada mediante JWT y contraseñas protegidas con BCrypt.
- Gestión de usuarios con dos roles: ADMIN y CLIENTE.
- Validación del rol vigente en el servidor para cada petición protegida. Un JWT anterior no conserva permisos que hayan sido retirados.
- Protección contra la eliminación o desactivación del último administrador activo.
- Administrador inicial: admin@gmail.com / admin123. Se crea únicamente si el correo no existe. Si ya existe, no se reemplazan sus datos ni se elevan automáticamente sus permisos.
- Catálogo de productos con imágenes, marcas y categorías.
- Carrito de compras y gestión de datos del cliente.
- Panel administrativo con dashboard, inventario, marcas, categorías, clientes, ventas y gestión de usuarios y roles.
- Gestión de detalles de venta: registro, consulta, edición y eliminación de líneas.
- Cálculos monetarios mediante BigDecimal en Java y tipos decimales en MySQL.
- Conservación del precio histórico de cada producto dentro del detalle de venta.
- Control transaccional del stock mediante bloqueo de productos.
- Validación de cantidades positivas y disponibilidad de stock.
- Registro y revisión administrativa de comprobantes de pago.
- Notificaciones relacionadas con las operaciones del sistema.

## Modelo de datos

La versión actual utiliza *11 tablas*:

1. usuario
2. rol
3. usuario_rol
4. cliente
5. categoria
6. marca
7. producto
8. venta
9. detalle_venta
10. pago
11. notificacion

La tabla usuario_rol gestiona la relación entre usuarios y roles. La tabla detalle_venta representa las líneas de productos asociadas a cada venta.

Las entidades se gestionan mediante JPA y las relaciones se definen en el modelo del backend.

## Gestión de ventas y pagos

El sistema diferencia el estado de la venta del estado del pago.

- El checkout registra la venta y genera un pago pendiente de revisión.
- El cliente adjunta el comprobante correspondiente al método de pago disponible.
- El administrador puede aprobar u observar el comprobante.
- Cuando el pago es aprobado, la venta puede continuar con el flujo operativo.
- El sistema contempla estados de preparación, entrega y seguimiento de la venta.
- No se integra una pasarela de pago real ni se realiza un cobro bancario automático.

*Regla de edición:* únicamente las ventas con estado REGISTRADA pueden modificarse. Las ventas que ya ingresaron al flujo de checkout o fueron confirmadas no pueden editarse mediante el módulo de detalles. Esta regla evita modificar el importe de una venta después de generar su pago.

## Base de datos y datos iniciales

La aplicación utiliza una base de datos independiente denominada *techzone_v2* para la versión modernizada.

No se debe apuntar esta versión a techzone_db, porque el modelo de datos cambió. La base anterior debe conservarse como respaldo hasta verificar la nueva versión.

El backend crea las tablas al iniciar mediante la configuración de JPA y ejecuta la inicialización de los datos básicos del sistema cuando corresponde.

La inicialización no genera productos ni ventas ficticias. Para conservar registros de una base anterior, se debe revisar database/LEEME.md y seguir el procedimiento de importación opcional después de realizar los respaldos correspondientes.

La importación de datos anteriores no se ejecuta automáticamente al iniciar la aplicación.

## Ejecución local en Windows sin Docker

### Requisitos

- MySQL 8.
- Java 17.
- Node.js 24 (recomendado).
- Git.
- Visual Studio Code o un IDE compatible.

### 1. Configurar el backend

Desde PowerShell, ingresar a la carpeta del backend:

powershell
cd backend


Configurar las variables de entorno para la conexión local:

powershell
$env:DB_URL="jdbc:mysql://localhost:3306/techzone_v2?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USER="root"
$env:DB_PASSWORD="TU_CONTRASEÑA_MYSQL"


Si MySQL no tiene contraseña:

powershell
$env:DB_PASSWORD=""


Iniciar el backend:

powershell
.\mvnw.cmd spring-boot:run


La aplicación estará disponible en:

- Backend: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

### 2. Configurar el frontend

Abrir otra terminal desde la carpeta raíz del proyecto:

powershell
cd frontend


Instalar las dependencias:

powershell
npm ci


Iniciar el servidor de desarrollo:

powershell
npm run dev


Abrir en el navegador:

http://localhost:5173

### 3. Acceso inicial

- Correo: admin@gmail.com
- Contraseña inicial: admin123

Se recomienda cambiar la contraseña inicial antes de utilizar el sistema en un entorno público o de producción.

### 4. Documentación de API

Swagger permite consultar y probar los endpoints del backend.

Para probar los endpoints protegidos:

1. Ejecutar /api/auth/login.
2. Copiar el JWT devuelto en la respuesta.
3. Seleccionar *Authorize* en Swagger.
4. Introducir el token.
5. Ejecutar los endpoints según los permisos del usuario autenticado.

## Ejecución con Docker Compose

Desde la raíz del proyecto, copiar el archivo de ejemplo:

powershell
Copy-Item .env.example .env


Editar .env y configurar las variables necesarias, especialmente las credenciales de base de datos y las claves de seguridad.

Iniciar los servicios:

powershell
docker compose up --build -d


Accesos:

- Aplicación: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html

Para detener los servicios:

powershell
docker compose down


El volumen de MySQL conserva los datos. No utilizar docker compose down -v si se desea mantener la información almacenada.

## Pruebas y validación

### Backend

Las pruebas automatizadas se ejecutan mediante Maven:

En Windows:

powershell
cd backend
.\mvnw.cmd clean test


En Linux:

bash
cd backend
bash mvnw clean test


Las pruebas de integración utilizan una base de datos H2 aislada, por lo que no modifican los datos de MySQL.

Se verifican aspectos como:

- Creación de las 11 tablas.
- Inicialización idempotente del administrador.
- Protección de contraseñas mediante BCrypt.
- Actualización de roles y validación de permisos con JWT anteriores.
- Protección del último administrador.
- Control del stock y consistencia de los importes.
- Conservación del precio histórico.
- Restricciones de edición de ventas.
- Validación de cantidades y disponibilidad de productos.

### Frontend

Instalar las dependencias y comprobar la compilación:

bash
npm ci
npm run build


### Integración continua

El proyecto utiliza *GitHub Actions* mediante el workflow:

.github/workflows/ci.yml

Se ejecuta automáticamente al realizar cambios en main, al crear solicitudes de integración hacia dicha rama o mediante ejecución manual.

El workflow contiene dos trabajos:

- Backend: configura Java 17 y ejecuta las pruebas automatizadas con Maven.
- Frontend: configura Node.js 24, instala dependencias y comprueba la compilación de React.

La última ejecución verificada finalizó correctamente, con ambos trabajos aprobados.

### Despliegue continuo

El proyecto utiliza servicios conectados al repositorio de GitHub:

- *Vercel:* despliegue automático del frontend.
- *Render:* despliegue del backend.
- *Railway:* alojamiento de MySQL.

Los despliegues de Vercel y las verificaciones de GitHub Actions se completaron satisfactoriamente en la última ejecución comprobada.

La validación integral de la infraestructura desplegada debe realizarse también mediante pruebas funcionales sobre los servicios publicados.

## Estructura del proyecto

### Frontend

text
frontend/
└── src/
    ├── app/
    │   └── rutas y configuración
    ├── features/
    │   ├── auth/
    │   ├── catalog/
    │   ├── cart/
    │   ├── account/
    │   └── admin/
    ├── shared/
    │   ├── layouts/
    │   ├── components/
    │   ├── services/
    │   └── utils/
    └── styles/


La estructura separa las funcionalidades principales, los componentes compartidos, los servicios de comunicación y los estilos de la aplicación.

### Backend

text
backend/
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/techzone/techzone/
    │   │       ├── config/
    │   │       ├── controller/
    │   │       ├── dto/
    │   │       ├── model/
    │   │       ├── repository/
    │   │       └── service/
    │   └── resources/
    └── test/
        ├── java/
        └── resources/


El backend utiliza una arquitectura por capas:

controller → service → repository → model

Los DTO controlan las entradas y salidas de los endpoints. La configuración de seguridad, inicialización y demás componentes transversales se encuentran en config.

Las entidades JPA no se exponen directamente desde los endpoints; se utilizan DTO para estructurar las respuestas.

## Documentación adicional

- database/LEEME.md: procedimiento de importación de datos anteriores.
- database/verificar.sql: consultas para verificar la estructura y consistencia de la base de datos.
- VALIDACION.md: registro de verificaciones y resultados del proyecto.
- .env.example: ejemplo de variables de entorno necesarias.
- .github/workflows/ci.yml: configuración de integración continua.

## Seguridad

- No subir archivos .env ni credenciales reales al repositorio.
- Configurar las claves JWT y las credenciales de base de datos mediante variables de entorno.
- Cambiar las credenciales iniciales del administrador.
- Mantener separadas las bases de datos de desarrollo, pruebas y producción.
- No compartir el archivo google u otros archivos de configuración que contengan secretos o credenciales.
