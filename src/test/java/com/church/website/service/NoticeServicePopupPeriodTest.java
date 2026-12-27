package com.church.website.service;

import com.church.website.entity.Notice;
import com.church.website.repository.NoticeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NoticeServicePopupPeriodTest {

    @Mock
    private NoticeRepository noticeRepository;

    private Notice notice(boolean popup, LocalDateTime start, LocalDateTime end) {
        return Notice.builder().title("t").content("c").popup(popup)
                .popupStartDate(start).popupEndDate(end).build();
    }

    @Test
    void 종료가_시작보다_빠르면_저장하지_않는다() {
        NoticeService service = new NoticeService(noticeRepository);
        LocalDateTime start = LocalDateTime.of(2026, 12, 27, 9, 0);

        assertThatThrownBy(() -> service.createNotice(notice(true, start, start.minusDays(1))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.updateNotice(1L, notice(true, start, start)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(noticeRepository, never()).save(any());
    }

    @Test
    void 팝업을_끄면_기간을_검사하지_않는다() {
        NoticeService service = new NoticeService(noticeRepository);
        LocalDateTime start = LocalDateTime.of(2026, 12, 27, 9, 0);

        service.createNotice(notice(false, start, start.minusDays(1)));

        verify(noticeRepository).save(any());
    }
}
