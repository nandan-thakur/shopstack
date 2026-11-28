package com.shopstack.notification.api;

import com.shopstack.common.web.PageResponse;
import com.shopstack.notification.repo.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public PageResponse<NotificationResponse> listForUser(@RequestParam long userId,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        size = Math.clamp(size, 1, 100);
        return PageResponse.from(
                notifications.findByUserId(userId,
                        PageRequest.of(Math.max(page, 0), size, Sort.by("sentAt").descending())),
                NotificationResponse::from);
    }
}
