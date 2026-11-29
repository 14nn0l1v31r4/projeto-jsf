package br.com.boxclube.infrastructure.adapter.in.web;

import br.com.boxclube.application.port.in.ListCatalogUseCase;
import br.com.boxclube.infrastructure.adapter.in.web.dto.CatalogDtos.BoxItemResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.CatalogDtos.CatalogResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.CatalogDtos.PlanResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {

	private final ListCatalogUseCase listCatalogUseCase;

	public CatalogController(ListCatalogUseCase listCatalogUseCase) {
		this.listCatalogUseCase = listCatalogUseCase;
	}

	@GetMapping("/catalogs")
	public List<CatalogResponse> listCatalogs() {
		return listCatalogUseCase.listActiveCatalogs().stream().map(CatalogResponse::from).toList();
	}

	@GetMapping("/plans")
	public List<PlanResponse> listPlans() {
		return listCatalogUseCase.listActivePlans().stream().map(PlanResponse::from).toList();
	}

	@GetMapping("/items")
	public List<BoxItemResponse> listItems(@RequestParam(required = false) String catalogCode) {
		return listCatalogUseCase.listActiveItems(catalogCode).stream().map(BoxItemResponse::from).toList();
	}
}
