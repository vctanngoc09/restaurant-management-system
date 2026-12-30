package vn.edu.ut.resto.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.model.StaffNotification;
import vn.edu.ut.resto.repository.StaffNotificationRepository;
import vn.edu.ut.resto.security.services.UserDetailsImpl;
import vn.edu.ut.resto.service.NotificationService;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private static final int PAGE_SIZE = 20;
    private final StaffNotificationRepository notifications;

    public record Inbox(List<StaffNotification> items, long unreadCount, boolean hasMore) {}

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<Inbox> list(@AuthenticationPrincipal UserDetailsImpl user,
                                   @RequestParam(required = false) Long before) {
        var types = NotificationService.visibleTypes(user);
        var rows = notifications.history(user.getId(), types, before == null ? Long.MAX_VALUE : before,
                PageRequest.of(0, PAGE_SIZE + 1));
        long unread = notifications.countByRecipientIdAndTypeInAndReadAtIsNull(user.getId(), types);
        var inbox = new Inbox(rows.subList(0, Math.min(rows.size(), PAGE_SIZE)), unread, rows.size() > PAGE_SIZE);
        return new ApiResponse<>(200, "Đã tải thông báo.", inbox);
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public ApiResponse<Integer> read(@AuthenticationPrincipal UserDetailsImpl user, @PathVariable long id) {
        return mark(user, id, id);
    }

    // A newer notification arriving while the menu is open must stay unread.
    @PatchMapping("/read-all")
    @Transactional
    public ApiResponse<Integer> readAll(@AuthenticationPrincipal UserDetailsImpl user, @RequestParam long through) {
        return mark(user, 1, through);
    }

    private ApiResponse<Integer> mark(UserDetailsImpl user, long start, long end) {
        int changed = notifications.markRead(user.getId(), NotificationService.visibleTypes(user),
                start, end, Instant.now());
        return new ApiResponse<>(200, "Đã cập nhật thông báo.", changed);
    }
}
