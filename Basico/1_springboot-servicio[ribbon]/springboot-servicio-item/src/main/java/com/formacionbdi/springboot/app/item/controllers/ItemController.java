package com.formacionbdi.springboot.app.item.controllers;

import java.util.List;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;

import com.formacionbdi.springboot.app.item.models.Producto;
import com.formacionbdi.springboot.app.item.models.Item;
import com.formacionbdi.springboot.app.item.models.service.ItemService;

@RestController
public class ItemController {

	private final Logger log = LoggerFactory.getLogger(ItemController.class);

	@Autowired
	//@Qualifier("serviceRestTemplate")
	@Qualifier("serviceFeign")
	private ItemService itemService;

	
	@GetMapping("/listar")
	public List<Item> listar() {
		return itemService.findAll();
	}

	
	@CircuitBreaker(name = "items", fallbackMethod = "metodoAlternativo")
	@GetMapping("/ver/{id}/cantidad/{cantidad}")
	public Item detalle(@PathVariable Long id,
			@PathVariable Integer cantidad) {

		// Simular error
		if(id.equals(10L)) {
			throw new IllegalStateException("Producto no encontrado!");
		}

		return itemService.findById(id, cantidad);
	}

	
	public Item metodoAlternativo(Long id,
			Integer cantidad,
			Throwable e) {

		log.error("ERROR EN CIRCUIT BREAKER: {}", e.getMessage());

		Item item = new Item();

		Producto producto = new Producto();

		item.setCantidad(cantidad);

		producto.setId(id);
		producto.setNombre("Carro de repuesto");
		producto.setPrecio(0.0);

		item.setProducto(producto);

		return item;
	}

	
	@CircuitBreaker(name = "items",
			fallbackMethod = "metodoAlternativoTimeLimiter")
	@TimeLimiter(name = "items")
	@GetMapping("/ver-timeout/{id}/cantidad/{cantidad}")
	public CompletableFuture<Item> detalleTimeout(
			@PathVariable Long id,
			@PathVariable Integer cantidad) {

		return CompletableFuture.supplyAsync(() -> {

			try {

				// Simular latencia
				TimeUnit.SECONDS.sleep(5L);

			} catch (InterruptedException e) {

				throw new RuntimeException(e);
			}

			return itemService.findById(id, cantidad);
		});
	}

	
	public CompletableFuture<Item> metodoAlternativoTimeLimiter(
			Long id,
			Integer cantidad,
			Throwable e) {

		log.error("ERROR TIME LIMITER: {}", e.getMessage());

		Item item = new Item();

		Producto producto = new Producto();

		item.setCantidad(cantidad);

		producto.setId(id);
		producto.setNombre("Servicio lento");
		producto.setPrecio(0.0);

		item.setProducto(producto);

		return CompletableFuture.completedFuture(item);
	}

	
	public List<Item> fallbackListar() {

		Producto producto = new Producto();

		producto.setId(0L);
		producto.setNombre("Producto no disponible");
		producto.setPrecio(0.0);

		Item item = new Item();

		item.setCantidad(0);
		item.setProducto(producto);

		return Arrays.asList(item);
	}

	
	@DeleteMapping("/eliminar/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@PathVariable Long id) {

		itemService.delete(id);
	}
}