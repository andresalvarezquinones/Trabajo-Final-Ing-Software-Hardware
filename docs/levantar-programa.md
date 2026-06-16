# 🚀 Guia de Inicio: Como levantar Base de Datos (Con docker),Backend (Java,Spring)  y Frontend (Node.js)

## Instalaciones a realizar necesarias
### Ire dando los comandos y forma de instalar a medida que sean necesarios

* Git
* Wsl y Ubuntu si tienen Windows o cualquier dijsto si tienen sistema operativo linux
(En el caso que tengan Windows, van a la pagina oficial de wsl y lo descargan. Automaticamente les va a instalar Ubuntu. Es un emulador de Linux para Windows. Es mas que suficiente para lo que vamos a hacer)
* Docker para linux (Es una linea de comandos dentro de la terminal linux, ya sea como sistema operativo o en Ubuntu)
* Java JDK 21
* Node.js v18 /20
* Dbeaver

## 1) Clonacion del repositorio

Creamos una carpeta donde estara alojado todo nuestro trabajo. Dentro de esta abrimos una terminal
Para clonar el repositorio

```bash
git clone https://github.com/ICOMP-UNC/sof-eng-2026-demandadenintendo.git
```
Luego de este comando deberiamos tener la carpeta "sof-eng-2026-demandadenintendo"

## 2) Limpieza de carpetas

Entraremos a la carpeta llamada Backend. Borraremos las llamadas Flask y Nestjs, quedandonos unicamente con la llamada Spring.

Dentro de Spring tendremos una nueva carpeta llamada "final-project" y un archivo suelto ".env.example". Deberemos cortar todo el contenido dentro de final-project y pegarlo directamente en la carpeta Backend.
Luego podremos borrar la carpeta "Spring" y "final-project".
Quedaria de esta forma nuestro sistema de carpetas.

### 📁 Estructura del Proyecto

```text
sof-eng-2026-demandadenintendo/
├── backend/
├── docker/
├── docs/
├── firmware/
├── frontend/
└── Trabajos Practicos/
```

Y dentro de backend deberia habernos quedado algo asi

```text
backend/
├── gradle/
├── src/
├── .env.example
├── .gitattributes
├── .gitignore
├── .java-version
├── build.gradle.kts
├── compose.yaml
├── gradle.properties
├── gradlew
├── gradlew.bat
├── README.md
└── settings.gradle.kts
```
## 3) Levantar la base de datos

Para visualizar la base de datos vamos a usar Dbeaver. Para descargarlo vamos directamente a su pagina oficial. Tiene instalador tanto para Windows como Linux. 

Una vez instalado Dbeaver vamos a abrir la consola en nuestro sistema Linux. 
Puede ser Ubuntu emulado en Windows o directamente Linux.

Nos vamos a posicionar en la carpeta del proyecto. Los codigos de ejemplo los voy a realizar como desde un Ubuntu emulado en Windows con wsl. El comando es cd y colocamos la ruta del proyecto. Como ejemplo colocamos la siguiente 

```bash
cd "/mnt/d/sof-eng-2026-demandadenintendo"
```
Desde la carpeta root donde ahora estamos, levantamos la configuracion de variables del entorno

```bash
cp .env.example .env
```

Ahora vamos a instalar Docker dentro de Linux.

```bash
rm -f get-docker.sh && curl -fsSL https://get.docker.com -o get-docker.sh && sudo sh get-docker.sh
```

Para comprobar la instalacion

```bash
docker --version
docker-compose --version
```

Una vez instalado Docker hay que encenderlo

```bash
sudo service docker start
```

Una vez iniciado debemos movernos a la carpeta de nuestro proyecto llamada "docker". Como ya estamos dentro del proyecto solamente tenemos que poner

```bash
cd docker
```

A continuacion levantamos el compose para el servidor Postgree de Base de Datos

```bash
sudo docker compose up -d
```

Una vez termine de procesar deberian ver un mensaje del estilo `"LOG: databse system is ready to accept connections"`. Para comprobar que todo esta correcto

```bash
docker-compose ps
```

Deberia salir el contenedor `soft-eng-postgres` con el estado "up"

Ahora vamos a poder conectarnos desde el gestor Dbeaver para ver la correcta creacion de la DB. 

En el archivo .env vamos a encontrar las credenciales para conectarnos

```
Host: localhost
Port: 5433
Database: soft_eng_db
Username: soft_eng_user
Password: dev_password_2026
```
De esta forma ya tendriamos levantada la DB y conectados a ella.

Una vez levantada la DB, vamos a ir a la carpeta de `backend,src,main,resources` y dentro del archivo application.properties (Lo abrimos con VisualStudioCode) vamos a cambiar las credenciales de conexion

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/soft_eng_db
    username: soft_eng_user
    password: dev_password_2026
```

## 4)Levantamos el Backend

Primero instalamos java JDK 21 

```bash
sudo apt update
sudo apt install openjdk-21-jdk -y
java -version
```

Al poner java - version nos deberia devolver algo como openjdk 21.x.x 
Luego desde la carpeta raiz del proyecto nos movemos a backend

```bash
cd backend
```

Levantamos el Backend con SpringBoot

```bash
./gradlew bootRun
```

Si todo sale bien deberiamos ver el logo de Spring y finalmente algo como `"Started FinalProjectApplication in x.xx seconds"`

Para comprobar que haya levantado correctamente entramos a alguna de estas direcciones. Por defecto levanta en el puerto 8080

- API: http://localhost:8080 
- Swagger UI: http://localhost:8080/swagger-ui.html
-------------------------------------------------------------------------------

<img src="./logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />

---------

**DemandadeNintendo** — Ingeniería de Software · FCEFyN · UNC