package vn.edu.ut.resto.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import vn.edu.ut.resto.model.enums.EExpenseFundingSource;

import java.time.LocalDate;

@Getter
@Setter
public class ExpenseFilterRequest {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @Positive(message = "ID hạng mục phải lớn hơn 0.")
    private Long categoryId;

    private EExpenseFundingSource fundingSource;

    @Size(max = 500, message = "Từ khóa không được vượt quá 500 ký tự.")
    private String keyword = "";

    @Positive(message = "ID người chi phải lớn hơn 0.")
    private Long spenderId;

    @Positive(message = "ID người tạo phải lớn hơn 0.")
    private Long createdById;

    @PositiveOrZero(message = "Số tiền tối thiểu không được âm.")
    @DecimalMax(value = "" + Double.MAX_VALUE, message = "Số tiền tối thiểu phải hữu hạn.")
    private Double minAmount;

    @PositiveOrZero(message = "Số tiền tối đa không được âm.")
    @DecimalMax(value = "" + Double.MAX_VALUE, message = "Số tiền tối đa phải hữu hạn.")
    private Double maxAmount;

    private String sortBy = "expenseDate";
    private String sortDir = "desc";

    @Min(value = 0, message = "Số trang không được nhỏ hơn 0.")
    private int page = 0;

    @Min(value = 1, message = "Kích thước trang phải từ 1 đến 50.")
    @Max(value = 50, message = "Kích thước trang phải từ 1 đến 50.")
    private int size = 10;
}
