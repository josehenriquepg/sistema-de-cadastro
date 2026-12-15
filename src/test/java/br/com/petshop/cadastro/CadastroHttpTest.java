package br.com.petshop.cadastro;

import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.compartilhado.erro.*;
import br.com.petshop.tutor.controller.TutorController;
import br.com.petshop.tutor.dto.TutorResposta;
import br.com.petshop.tutor.service.TutorService;
import br.com.petshop.pet.controller.PetController;
import br.com.petshop.pet.service.PetService;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CadastroHttpTest {
    private final TutorService tutores = mock(TutorService.class);
    private final PetService pets = mock(PetService.class);
    private MockMvc mvc;
    @BeforeEach void configurar() {
        mvc = MockMvcBuilders.standaloneSetup(new TutorController(tutores), new PetController(pets))
                .setControllerAdvice(new TratamentoGlobalErros()).build();
    }
    @Test void validaCorpoSemChamarService() throws Exception {
        mvc.perform(post("/api/v1/tutores").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\" \",\"telefone\":\"123\",\"email\":\"errado\",\"endereco\":\"Rua\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.email").exists());
        verifyNoInteractions(tutores);
    }
    @Test void rejeitaPaginacaoForaDosLimites() throws Exception {
        mvc.perform(get("/api/v1/tutores").param("tamanho", "101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/pets").param("pagina", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/pets").param("tamanho", "0")).andExpect(status().isBadRequest());
        verifyNoInteractions(tutores, pets);
    }
    @Test void retorna404Padronizado() throws Exception {
        var id = UUID.randomUUID();
        when(tutores.buscar(id)).thenThrow(new RecursoNaoEncontradoException("Tutor não encontrado."));
        mvc.perform(get("/api/v1/tutores/" + id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404)).andExpect(jsonPath("$.detail").value("Tutor não encontrado."));
    }
    @Test void rejeitaIdEJsonInvalidos() throws Exception {
        mvc.perform(get("/api/v1/tutores/invalido")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/pets").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
    }
    @Test void responde201ComLocalizacaoEDto() throws Exception {
        var id = UUID.randomUUID();
        when(tutores.criar(any())).thenReturn(new TutorResposta(id, "É", "123", "a@b.com", "Rua", true));
        mvc.perform(post("/api/v1/tutores").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"É\",\"telefone\":\"123\",\"email\":\"a@b.com\",\"endereco\":\"Rua\"}"))
                .andExpect(status().isCreated()).andExpect(header().string("Location", "/api/v1/tutores/" + id))
                .andExpect(jsonPath("$.nome").value("É")).andExpect(jsonPath("$.versao").doesNotExist());
    }
    @Test void retornaEnvelopeDePaginacao() throws Exception {
        when(tutores.listar(null, 0, 20)).thenReturn(new PaginaResposta<>(List.of(), 0, 20, 0, 0));
        mvc.perform(get("/api/v1/tutores")).andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo").isArray()).andExpect(jsonPath("$.totalElementos").value(0));
    }
    @Test void desativacaoRetorna204() throws Exception {
        var id = UUID.randomUUID();
        mvc.perform(patch("/api/v1/pets/" + id + "/desativar")).andExpect(status().isNoContent());
        verify(pets).desativar(id);
    }
}
