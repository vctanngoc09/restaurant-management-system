package vn.edu.ut.resto.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.dto.request.ExpenseRequest;
import vn.edu.ut.resto.dto.response.ExpenseResponse;
import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.exception.ResourceNotFoundException;
import vn.edu.ut.resto.exception.UnauthorizedException;
import vn.edu.ut.resto.mapper.ExpenseMapper;
import vn.edu.ut.resto.model.Expense;
import vn.edu.ut.resto.model.ExpenseCategory;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.repository.ExpenseCategoryRepository;
import vn.edu.ut.resto.repository.ExpenseRepository;
import vn.edu.ut.resto.repository.UserRepository;
import vn.edu.ut.resto.service.CurrentUserService;
import vn.edu.ut.resto.service.ExpenseService;

@Service
public class ExpenseServiceImpl implements ExpenseService {

    @Autowired
    private ExpenseRepository expenseRepository;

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
    @Transactional(readOnly = true)
    public Page<ExpenseResponse> getAllExpenses(int page, int size) {
        if (page < 0) {
            throw new InvalidOperationException("Số trang không được nhỏ hơn 0.");
        }

        if (size <= 0 || size > 50) {
            throw new InvalidOperationException("Số lượng chi phí mỗi trang phải từ 1 đến 50.");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "expenseDate", "id")
        );

        return expenseRepository.findAll(pageable)
                .map(expenseMapper::toResponse);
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
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khoản chi có ID: " + id
                ));

        expenseRepository.delete(expense);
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
 
