package com.yallafood.menuservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.yallafood.menuservice.service.PlatImageStorageService;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MenuServiceApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private PlatImageStorageService platImageStorageService;

	@Test
	void contextLoads() {
	}

	@Test
	void servesDishImagesWithoutAuthentication() throws Exception {
		when(platImageStorageService.findImage("missing-image"))
				.thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

		mockMvc.perform(get("/menus/plats/missing-image/image"))
				.andExpect(status().isNotFound());
	}

}
