package br.com.petshop.cadastro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.validation.*;
import org.junit.jupiter.api.*;
import br.com.petshop.tutor.dto.TutorRequisicao;
import br.com.petshop.pet.dto.PetRequisicao;
import static org.assertj.core.api.Assertions.assertThat;

class ValidacaoCadastroTest {
    private static ValidatorFactory factory;
    private static Validator validator;
    @BeforeAll static void iniciar() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }
    @AfterAll static void fechar() { factory.close(); }
    @Test void aceitaNomeCurtoEAcentuado() {
        assertThat(validator.validate(new TutorRequisicao(" É ", "+55 (11) 99999-1234",
                "a@exemplo.com", "Rua A"))).isEmpty();
        assertThat(validator.validate(pet("Ó", LocalDate.now(), new BigDecimal("0.001")))).isEmpty();
    }
    @Test void rejeitaNomeVazioEEmailInvalido() {
        assertThat(validator.validate(new TutorRequisicao("  ", "11999991234", "invalido", "Rua A")))
                .extracting(e -> e.getPropertyPath().toString()).contains("nome", "email");
    }
    @Test void rejeitaNascimentoFuturoEPesoZero() {
        assertThat(validator.validate(pet("Ló", LocalDate.now().plusDays(1), BigDecimal.ZERO)))
                .extracting(e -> e.getPropertyPath().toString()).contains("dataNascimento", "peso");
    }
    @Test void rejeitaPesoForaDaPrecisaoDoBanco() {
        assertThat(validator.validate(pet("Ló", null, new BigDecimal("100000.000")))).isNotEmpty();
        assertThat(validator.validate(pet("Ló", null, new BigDecimal("1.0001")))).isNotEmpty();
    }
    @Test void permiteDadosDesconhecidosDoPet() {
        assertThat(validator.validate(pet("Ló", null, null))).isEmpty();
    }
    private PetRequisicao pet(String nome, LocalDate nascimento, BigDecimal peso) {
        return new PetRequisicao(nome, "Cão", null, nascimento, peso, null, UUID.randomUUID());
    }
}
