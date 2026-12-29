package vn.edu.ut.resto.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import vn.edu.ut.resto.dto.request.ExpenseRequest;
import vn.edu.ut.resto.model.ExpenseCategory;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.EExpenseFundingSource;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseMapperTest {
    private final ExpenseMapper mapper = new ExpenseMapper();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void legacyExpenseHasNoAssumedCashImpact() {
        var expense = mapper.toEntity(new ExpenseRequest(), new ExpenseCategory(), null, new User());
        var response = mapper.toResponse(expense);
        assertNull(response.getFundingSource());
        assertFalse(json.valueToTree(response).has("fundingSourceLabel"));
    }

    @Test
    void sourceChangesOnlyWhenProvided() throws JsonProcessingException {
        var request = json.readValue("""
                {"amount":150000,"fundingSource":"CASH_DRAWER"}
                """, ExpenseRequest.class);
        var expense = mapper.toEntity(request, new ExpenseCategory(), null, new User());
        assertEquals(EExpenseFundingSource.CASH_DRAWER, mapper.toResponse(expense).getFundingSource());

        request.setFundingSource(null);
        mapper.updateEntity(request, expense);
        assertEquals(EExpenseFundingSource.CASH_DRAWER, expense.getFundingSource());

        request.setFundingSource(EExpenseFundingSource.BANK_TRANSFER);
        mapper.updateEntity(request, expense);
        var response = json.valueToTree(mapper.toResponse(expense));
        assertEquals("BANK_TRANSFER", response.path("fundingSource").asText());
        assertFalse(response.has("fundingSourceLabel"));
    }

    @Test
    void amountMustBeFiniteAndPositive() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var request = new ExpenseRequest();
            request.setCategoryId(1L);
            for (Double amount : new Double[]{null, 0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY}) {
                request.setAmount(amount);
                assertFalse(validator.validate(request).isEmpty());
            }
            request.setAmount(150000.0);
            assertTrue(validator.validate(request).isEmpty());
        }
    }

    @Test
    void rejectsUnknownFundingSource() {
        assertThrows(JsonProcessingException.class,
                () -> json.readValue("{\"fundingSource\":\"OTHER\"}", ExpenseRequest.class));
    }
}
