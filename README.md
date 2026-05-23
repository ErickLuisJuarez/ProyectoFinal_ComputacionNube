# Proyecto Final: Resilience4J y Circuit Breaker

### Materia: Seminario de Ciencias de la Computación B: Computación en la Nube

**Profesor:** Gustavo Márquez Flores

### Integrantes:

* **Luis Mario Solares Ramos** - No.cuenta: 321057110
* **Erick Luis Juarez** - No.cuenta: 321140153

---

# 1. Introducción

Esta práctica es la continuación de las tareas anteriores desarrolladas utilizando arquitectura de microservicios con **Spring Boot** y **Spring Cloud**.

En esta actividad se implementó el patrón **Circuit Breaker** mediante la librería **Resilience4J**, con el objetivo de manejar fallas y tiempos de espera excesivos dentro de los microservicios.

Se utilizaron las anotaciones:

* `@CircuitBreaker`
* `@TimeLimiter`

para detectar errores y latencia en las peticiones realizadas al microservicio de productos.

Además, se configuró un archivo `application.yml` con parámetros personalizados para controlar el comportamiento del Circuit Breaker.

---

# 2. Estructura del Proyecto

El desarrollo se realizó utilizando **Spring Tools for Eclipse (STS)** y proyectos Maven independientes.

Los microservicios utilizados fueron:

* **springboot-servicio-eureka-server**  
Servidor Eureka encargado del descubrimiento de servicios.

* **springboot-servicio-productos**  
Microservicio encargado de la información de productos/autos.

* **springboot-servicio-item**  
Microservicio consumidor que implementa Resilience4J y realiza las llamadas hacia productos.

---

# 3. Configuración de Resilience4J

Se configuró el archivo `application.yml` dentro del microservicio `springboot-servicio-item`.

```yml
resilience4j:
  circuitbreaker:
    configs:
      defecto:
        sliding-window-size: 6
        failure-rate-threshold: 50
        wait-duration-in-open-state: 20s
        permitted-number-of-calls-in-half-open-state: 4
        slow-call-rate-threshold: 50
        slow-call-duration-threshold: 2s

    instances:
      items:
        base-config: defecto

  timelimiter:
    configs:
      defecto:
        timeout-duration: 2s

    instances:
      items:
        base-config: defecto
```

Esta configuración permite:

* Detectar múltiples fallas consecutivas.
* Abrir automáticamente el circuito cuando el porcentaje de error supera el 50%.
* Controlar llamadas lentas.
* Ejecutar métodos alternativos cuando existe latencia o errores.

---

# 4. Implementación del Circuit Breaker

Dentro de `ItemController.java` se programó el manejo de fallas utilizando `@CircuitBreaker`.

Cuando un producto no existe, se lanza una excepción:

```java
throw new IllegalStateException("Producto no encontrado!");
```

y automáticamente se ejecuta un método alternativo (`fallback`).

## Método principal

```java
@GetMapping("/ver/{id}/cantidad/{cantidad}")
@CircuitBreaker(name = "items", fallbackMethod = "metodoAlternativo")
public Item detalle(@PathVariable Long id, @PathVariable Integer cantidad){

    if(id.equals(10L)) {
        throw new IllegalStateException("Producto no encontrado!");
    }

    return itemService.findById(id, cantidad);
}
```

## Método alternativo

```java
public Item metodoAlternativo(Long id, Integer cantidad, Throwable e) {

    Producto producto = new Producto();

    producto.setId(id);
    producto.setMarca("Carro de repuesto");
    producto.setPrecio(0.0);

    Item item = new Item();
    item.setCantidad(cantidad);
    item.setProducto(producto);

    return item;
}
```

---

# 5. Implementación del TimeLimiter

También se programó un método para simular latencia utilizando:

```java
TimeUnit.SECONDS.sleep(5L);
```

Esto provoca que Resilience4J detecte que la petición excede el tiempo permitido y ejecute automáticamente el método alternativo.

## Método con latencia

```java
@GetMapping("/ver-timeout/{id}/cantidad/{cantidad}")
@TimeLimiter(name = "items", fallbackMethod = "metodoAlternativoTimeLimiter")
public CompletableFuture<Item> detalleTimeout(@PathVariable Long id,
@PathVariable Integer cantidad){

    return CompletableFuture.supplyAsync(() -> {

        try {
            TimeUnit.SECONDS.sleep(5L);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        return itemService.findById(id, cantidad);
    });
}
```

## Método alternativo por timeout

```java
public CompletableFuture<Item> metodoAlternativoTimeLimiter(Long id,
Integer cantidad, Throwable e){

    Producto producto = new Producto();

    producto.setId(id);
    producto.setMarca("Servicio lento");
    producto.setPrecio(0.0);

    Item item = new Item();
    item.setCantidad(cantidad);
    item.setProducto(producto);

    return CompletableFuture.supplyAsync(() -> item);
}
```

---

# 6. Evidencias de Funcionamiento

## A. Funcionamiento normal del microservicio

Petición realizada correctamente al producto existente.

### URL utilizada

```txt
http://localhost:8002/ver/1/cantidad/5
```

### Resultado

El microservicio responde normalmente mostrando la información completa del producto consultado.

### Captura

```md
![funcionamiento_normal](img/funcionamiento_normal.png)
```

---

## B. Activación del Circuit Breaker

Se provocó una excepción utilizando el ID `10` para activar el método alternativo.

### URL utilizada

```txt
http://localhost:8002/ver/10/cantidad/5
```

### Resultado

* Se ejecutó automáticamente el método fallback.
* Se devolvió un producto alternativo.
* El producto mostrado tiene el nombre `"Carro de repuesto"`.

### Captura

```md
![circuit_breaker](img/circuit_breaker.png)
```

---

## C. Activación del TimeLimiter

Se simuló latencia utilizando `TimeUnit.SECONDS.sleep(5L)`.

### URL utilizada

```txt
http://localhost:8002/ver-timeout/1/cantidad/5
```

### Resultado

* La petición excedió el tiempo permitido.
* Se activó automáticamente el fallback del `@TimeLimiter`.
* Se devolvió un producto alternativo llamado `"Servicio lento"`.

### Captura

```md
![time_limiter](img/time_limiter.png)
```

---

# 7. Logs de Error

También se agregaron mensajes en consola mediante logger para identificar cuándo se activan los métodos alternativos.

Ejemplo:

```java
private Logger log = LoggerFactory.getLogger(ItemController.class);

log.error(e.getMessage());
```

Esto permite observar en consola los errores generados por:

* Productos inexistentes.
* Tiempos de espera excedidos.
* Activación automática del Circuit Breaker.

---

# 8. Conclusiones

Con esta práctica se logró implementar correctamente el patrón **Circuit Breaker** utilizando **Resilience4J** dentro de una arquitectura de microservicios con Spring Boot.

Se comprobó el funcionamiento de:

* Manejo de errores mediante `@CircuitBreaker`.
* Manejo de latencia mediante `@TimeLimiter`.
* Métodos alternativos (`fallback`).
* Configuración personalizada mediante `application.yml`.

Además, se observó cómo Resilience4J ayuda a mantener estable el sistema ante fallas o servicios lentos, evitando que una petición afecte a todo el sistema distribuido.

Finalmente, se logró integrar correctamente Eureka, Spring Boot y Resilience4J dentro de una arquitectura de microservicios funcional y tolerante a fallas.
