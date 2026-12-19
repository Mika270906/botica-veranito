# Botica Veranito

Sistema de escritorio para controlar el stock de una botica y avisar a tiempo cuándo hay que reponer. También incluye ventas, caja, medicamentos controlados y reportes.

> Proyecto académico. "Botica Veranito" es un nombre ficticio: cambiamos el nombre y el logo de la botica real por privacidad. Los documentos de identidad (DNI, RUC, carné) de la base de datos son ficticios.

## Por qué lo hice

Una compañera de la universidad y yo desarrollamos este proyecto para una cadena de boticas de Lima que atiende todos los días, con receta médica y de venta libre. En cada local el equipo es pequeño y cada persona tiene una función. El Técnico Farmacéutico atiende en el mostrador, el Químico Farmacéutico controla los medicamentos controlados, las alergias y los productos vencidos, y el Administrador recibe la mercadería y decide los pedidos.

Visitamos la botica, observamos cómo trabajan, fuimos como clientes y entrevistamos al administrador. Encontramos un problema claro: **su sistema solo dice si un producto tiene stock o no, pero no avisa cuando se está por acabar ni cuando ya se acabó.**

Esto causaba tres cosas:

1. **Ventas perdidas.** El faltante se descubría recién cuando el cliente pedía el producto. El personal solo podía decir que no había, y el cliente se iba sin comprar.
2. **Búsqueda a mano con el cliente esperando.** En una visita vimos a un trabajador preguntarle a un compañero si quedaba un medicamento en el almacén, mientras el cliente esperaba en caja. La respuesta fue "busca, tal vez todavía queda".
3. **Reposición tarde.** El administrador se enteraba del faltante después de que ocurría. En una visita como cliente pedimos un medicamento y nos dijeron que se había agotado días antes y que recién iban a hacer el pedido.

En resumen, sin alertas la información no llegaba a tiempo del mostrador a la administración, y eso generaba ventas perdidas y demoras al reponer.

Por eso el sistema se centra en una idea: **avisar cuando un producto llega a su stock mínimo o se agota, y darle al administrador la información para pedir a tiempo.**

## Qué problema resuelve cada parte

| Problema que vimos | Qué hace el sistema |
|---|---|
| El stock solo dice "hay" o "no hay", sin aviso | Alerta automática cuando el producto llega al mínimo o a cero |
| El personal busca a mano mientras el cliente espera | El técnico recibe el aviso de stock bajo o agotado en sus notificaciones, sin preguntar a nadie |
| El administrador se entera tarde del faltante | Se crea una solicitud de reposición apenas el producto llega al mínimo, con una cantidad sugerida |
| No hay registro confiable de entradas y salidas | Kardex con cada movimiento y recepción de mercadería por lote |
| El stock del sistema puede no coincidir con el del estante | Conteo físico para comparar contra el sistema |

Además, el sistema incluye:

- Ventas con boleta y factura, pago en efectivo o tarjeta, y puntos para clientes.
- Aviso de lotes próximos a vencer y de lotes vencidos, con opción de ponerlos en cuarentena.
- Ventas de medicamentos controlados. El técnico deriva la venta al químico de turno, que revisa la receta. La receta queda retenida en el Libro de Control.
- Anulación de ventas autorizada con PIN, con registro de quién pidió y quién autorizó.
- Caja por empleado, asistencia y notificaciones.
- Tres roles: Técnico Farmacéutico, Químico Farmacéutico y Administrador.

## Cómo evolucionó el diseño

Antes de programar, diseñamos la experiencia de usuario en etapas y la fuimos ajustando con lo que dijo el administrador de la botica.

**1. Prototipo de baja fidelidad.** Un boceto rápido para acordar qué pantallas hacían falta y cómo se movía el usuario entre ellas.

![Prototipo de baja fidelidad](docs/prototipo-baja.png)

**2. Prototipo de alta fidelidad.** Las pantallas con colores, tipografía y datos de ejemplo, listas para mostrarle al usuario.

![Prototipo de alta fidelidad](docs/prototipo-alta.png)

**3. Primera versión del sistema.**

![Primera versión](docs/version-1.png)

**4. Versión final.** Incluye los cambios que salieron de la entrevista y de las pruebas con el usuario.

![Versión final](docs/version-final.png)

## Diseño y experiencia de usuario

El sistema lo usa personal que atiende todo el día y con el cliente esperando. Por eso el diseño busca que se vea claro, que no canse la vista y que cada persona encuentre rápido lo que necesita.

### Colores

| Uso | Color |
|---|---|
| Menú lateral y títulos | Verde oscuro `#263831` |
| Botones y elementos activos | Verde `#547C6B` |
| Fondo de pantallas | Gris verdoso muy claro `#F4F6F5` |
| Tarjetas y tablas | Blanco y gris verdoso suave `#DCE4E0` |
| Texto | Casi negro `#111827` |

- **Verde.** Es el color que la gente asocia con salud y con una botica. Un verde apagado transmite calma y confianza, y no cansa la vista en turnos largos.
- **Fondo claro.** Hace que las tablas con muchos datos se lean con facilidad.
- **Colores de alerta aparte.** Los avisos usan colores distintos al verde de la marca, para que una alerta de stock o de vencimiento se note y no se confunda con un botón normal.
- **Contraste.** El texto blanco sobre el verde de los botones tiene un contraste de 4.7 a 1, y sobre el verde oscuro del menú llega a 12.4 a 1. Ambos pasan el mínimo de legibilidad que recomienda WCAG (4.5 a 1) para texto normal.

### Tipografía

Usamos **Jost** para los títulos y **Red Hat Text** para el resto. Son fuentes limpias y fáciles de leer en pantalla, incluso con letra pequeña en tablas.

### Decisiones de experiencia de usuario

- **Cada rol ve solo lo suyo.** El menú y las notificaciones cambian según sea Técnico, Químico o Administrador, para que nadie vea avisos que no puede atender. El técnico recibe stock bajo, vencimientos, mercadería recibida y el resultado de las recetas que derivó. Las ventas controladas le llegan solo al químico, y la reposición solo al administrador.
- **Las alertas aparecen solas.** El personal no tiene que ir a buscar el stock: el aviso le llega en notificaciones, con un número rojo sobre el ícono de la cuenta.
- **Autorización rápida en el mostrador.** Para anular una venta, el técnico elige el motivo y el Químico o el Administrador se elige de una lista y confirma con su propio PIN (de 4 a 6 dígitos), sin cerrar sesión. Una venta solo se puede anular el mismo día, para evitar errores y cambios en una caja ya cerrada.
- **Mensajes en palabras simples.** Los errores dicen qué pasó y qué hacer, por ejemplo "PIN incorrecto" o "Solo se puede anular el mismo día de la venta".
- **Pruebas con el usuario real.** Le mostramos el prototipo al administrador de la botica, escuchamos su opinión y aplicamos sus recomendaciones.

## Cómo funciona la reposición

1. Cada venta pagada descuenta el stock.
2. Si el producto llega a su mínimo o se agota, el sistema crea una solicitud de reposición (sin duplicarla).
3. El Administrador ve la alerta y hace el pedido al proveedor.
4. Cuando llega la mercadería, el Administrador registra la recepción con el número de lote y la fecha de vencimiento, y el stock se actualiza.

Los lotes vencidos no cuentan como stock disponible. Si se anula una venta, los productos vuelven al stock de su mismo lote y queda un movimiento de entrada en el kardex.

## Cómo ingresar (usuarios de demostración)

Hay una sola pantalla de inicio de sesión. Según el usuario con el que entres, el menú y las notificaciones cambian: cada rol ve solo lo suyo. Los usuarios son ficticios y existen solo en la base de datos de prueba.

| Rol | Usuario | Contraseña | Qué puede hacer |
|---|---|---|---|
| Técnico Farmacéutico | `tecnico` | `tecnico1234` | Atiende en el mostrador: catálogo de ventas, cobro, clientes y caja. Deriva las ventas de medicamentos controlados al Químico. Recibe avisos de stock bajo, vencimientos y mercadería recibida. |
| Químico Farmacéutico | `quimico` | `quimico1234` | Vende y revisa los medicamentos controlados, retiene la receta en el Libro de Control y accede a la gestión farmacéutica. Autoriza anulaciones con su PIN. |
| Administrador | `administrador` | `administrador1234` | Recibe la mercadería, ve el stock y las alertas, decide las solicitudes de reposición, registra trabajadores y consulta los reportes. |

El PIN para autorizar anulaciones es distinto de la contraseña (de 4 a 6 dígitos). Cada usuario lo cambia en **Cuenta > Perfil > PIN de anulaciones**.

Estas claves son solo para probar el sistema en tu computadora. Si usas el proyecto en un entorno real, cámbialas.

## Tecnologías

Aplicación de escritorio (JavaFX) conectada a MySQL.
Java 26, JavaFX 25, Maven, MySQL 8 y NetBeans.
El código está separado en capas: `view`, `controller`, `service`, `repository`, `mapper`, `model` y `util`.

## Cómo ejecutarlo

1. Instala MySQL 8 y crea la base de datos ejecutando el archivo `database/boticaveranito.sql`.
2. Abre el proyecto en NetBeans.
3. Indica la clave de tu MySQL en Project Properties > Run > VM Options: `-Dbotica.db.pass=TU_CLAVE`. También sirve la variable de entorno `BOTICA_DB_PASS`.
4. Ejecuta el proyecto.

La clave de la base de datos no está en el código a propósito.

## Mejoras futuras

- Versión web con Spring Boot. Este proyecto es una aplicación de escritorio, mientras que el sistema actual de la botica funciona como una página web. La siguiente versión se haría en Spring Boot para que se use desde el navegador, con las tablas generadas desde las clases del sistema, y se conectaría a una base de datos en la nube para que varios locales compartan el stock. Requeriría un modo sin conexión para seguir vendiendo si se cae el internet.
- Consulta automática de DNI y RUC: al escribir el documento del cliente, el sistema trae el nombre desde un servicio externo, en lugar de escribirlo a mano.
- Aviso en la pantalla de venta cuando un medicamento tiene un lote vencido o próximo a vencer, indicando el lote y su ubicación en el estante.
- Botón para que el Administrador restablezca el PIN de un Químico.
- Conectar a la base de datos las pantallas de apoyo que todavía usan datos de demostración.

## Limitaciones conocidas

- El sistema usa una sola base de datos MySQL y no sincroniza el stock entre locales.
- Las contraseñas y los PIN se guardan con hash SHA-256 y una sal fija. Es suficiente para fines académicos. En un sistema real se usaría BCrypt o Argon2, con una sal distinta por usuario.
- Las reglas sobre recetas de medicamentos controlados se basan en la entrevista con una botica. No son asesoría legal ni se validaron con Digemid.

## Autores

Proyecto desarrollado por Erly y una compañera de la universidad, estudiantes de Ingeniería Empresarial y de Sistemas de la Universidad Científica del Sur.

### Mi rol

- Fui a la botica a entrevistar al administrador, recogí sus frustraciones y lo que necesitaba, y de ahí salieron los requisitos.
- Priorización de requisitos y planeamiento del proyecto.
- Diseño de la experiencia de usuario (UI/UX) y prototipos de baja y alta fidelidad.
- Diseño de la arquitectura y de las reglas de negocio.
- Diseño y creación de la base de datos.
- Desarrollo del sistema, con apoyo de IA, y corrección de errores.
- Contexto del negocio y los procesos AS-IS y TO-BE.

La documentación del proyecto la hicimos entre las dos.