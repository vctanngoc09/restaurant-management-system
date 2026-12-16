package vn.edu.ut.resto.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.dto.request.ExpenseFilterRequest;
import vn.edu.ut.resto.dto.request.ExpenseRequest;
import vn.edu.ut.resto.dto.response.ExpensePageResponse;
import vn.edu.ut.resto.dto.response.ExpenseResponse;
import vn.edu.ut.resto.dto.response.PageResponse;
import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.exception.ResourceNotFoundException;
import vn.edu.ut.resto.exception.UnauthorizedException;
import vn.edu.ut.resto.mapper.ExpenseMapper;
import vn.edu.ut.resto.model.DailyReport;
import vn.edu.ut.resto.model.Expense;
import vn.edu.ut.resto.model.ExpenseCategory;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.repository.ExpenseCategoryRepository;
import vn.edu.ut.resto.repository.ExpenseRepository;
import vn.edu.ut.resto.repository.PaymentRepository;
import vn.edu.ut.resto.repository.UserRepository;
import vn.edu.ut.resto.service.CurrentUserService;
import vn.edu.ut.resto.service.DailyReportService;
import vn.edu.ut.resto.service.ExpenseService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class ExpenseServiceImpl implements ExpenseService {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private DailyReportService dailyReportService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ExpenseCategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private ExpenseMapper expenseMapper;

    @Override
    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request) {
        User createdBy = currentUserService.findCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("Tài khoản đăng nhập không còn tồn tại!"));
        ExpenseCategory category = findActiveCategory(request.getCategoryId());
        User spender = findSpender(request.getSpenderId());
        Expense expense = expenseMapper.toEntity(request, category, spender, createdBy);

        Expense savedExpense = expenseRepository.save(expense);
        return expenseMapper.toResponse(savedExpense);
    }

    @Override
    @Transactional
    public ExpensePageResponse getAllExpenses(ExpenseFilterRequest filter) {
        LocalDate start = filter.getStartDate() != null ? filter.getStartDate() : filter.getEndDate();
        LocalDate end = filter.getEndDate() != null ? filter.getEndDate() : start;
        if (start != null && start.isAfter(end)) {
            throw new InvalidOperationException("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
        }
        if (filter.getMinAmount() != null && filter.getMaxAmount() != null
                && filter.getMinAmount() > filter.getMaxAmount()) {
            throw new InvalidOperationException("Số tiền tối thiểu không được lớn hơn số tiền tối đa.");
        }

        filter.setKeyword(filter.getKeyword() == null ? "" : filter.getKeyword().trim().toLowerCase(Locale.ROOT));
        PageRequest pageable = PageRequest.of(filter.getPage(), filter.getSize(), expenseSort(filter));
        Page<ExpenseResponse> expenses = expenseRepository.findFiltered(start, end, filter, pageable)
                .map(expenseMapper::toResponse);

        // Only the period affects restaurant-wide KPIs, regardless of ledger filters and pagination.
        List<ExpenseRepository.CategoryTotals> categories = expenseRepository.summarizePeriod(start, end);
        BigDecimal totalExpenses = categories.stream().map(ExpenseRepository.CategoryTotals::getTotalExpenses)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long count = categories.stream().mapToLong(ExpenseRepository.CategoryTotals::getExpenseCount).sum();
        List<ExpensePageResponse.CategoryTotal> breakdown = categories.stream()
                .limit(4)
                .map(row -> new ExpensePageResponse.CategoryTotal(row.getCategoryName(), row.getTotalExpenses()))
                .toList();
        BigDecimal filteredTotal = expenseRepository.sumFiltered(start, end, filter);
        BigDecimal revenue = start == null
                ? paymentRepository.sumPaidAmount(EPaymentStatus.SUCCESS)
                : dailyReportService.getOrSyncReportsInRange(start, end).stream()
                        .map(DailyReport::getTotalRevenue)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        ExpensePageResponse.Summary summary = new ExpensePageResponse.Summary(
                revenue, totalExpenses, count
        );
        return new ExpensePageResponse(PageResponse.from(expenses), start, end, summary, filteredTotal, breakdown);
    }

    private Sort expenseSort(ExpenseFilterRequest filter) {
        String sortBy = filter.getSortBy();
        if (!"expenseDate".equals(sortBy) && !"amount".equals(sortBy)) {
            throw new InvalidOperationException("Chỉ hỗ trợ sắp xếp theo expenseDate hoặc amount.");
        }
        Sort.Direction direction = Sort.Direction.fromOptionalString(filter.getSortDir())
                .orElseThrow(() -> new InvalidOperationException("Chiều sắp xếp phải là asc hoặc desc."));
        return Sort.by(direction, sortBy).and(Sort.by(Sort.Direction.DESC, "id"));
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseResponse getExpenseById(Long id) {
        Expense expense = expenseRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khoản chi có ID: " + id
                ));

        return expenseMapper.toResponse(expense);
    }

    @Override
    @Transactional
    public ExpenseResponse updateExpense(Long id, ExpenseRequest request) {
        Expense expense = expenseRepository.findForUpdateById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khoản chi có ID: " + id
                ));

        if (!expense.getCategory().getId().equals(request.getCategoryId())) {
            expense.setCategory(findActiveCategory(request.getCategoryId()));
        }
        expenseMapper.updateEntity(request, expense);

        expense.setSpender(findSpender(request.getSpenderId()));

        Expense updatedExpense = expenseRepository.save(expense);
        return expenseMapper.toResponse(updatedExpense);
    }

    @Override
    @Transactional
    public void deleteExpense(Long id) {
        Expense expense = expenseRepository.findForUpdateById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khoản chi có ID: " + id
                ));

        User deletedBy = currentUserService.findCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("Tài khoản đăng nhập không còn tồn tại!"));
        expense.markDeleted(deletedBy.getId());
    }

    private User findSpender(Long spenderId) {
        if (spenderId == null) {
            return null;
        }

        return userRepository.findById(spenderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên có ID: " + spenderId));
    }

    private ExpenseCategory findActiveCategory(Long categoryId) {
        ExpenseCategory category = categoryRepository.findForAssignmentById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục chi phí có ID: " + categoryId));
        if (!category.isActive()) {
            throw new InvalidOperationException("Danh mục chi phí đã ngừng sử dụng!");
        }
        return category;
    }
}
 
