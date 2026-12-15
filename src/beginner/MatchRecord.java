package beginner;

import java.time.LocalDateTime;

// DB에서 읽은 한 경기의 전적을 담는 자료형이다.
public record MatchRecord(
        long matchId,                 // 경기 번호
        LocalDateTime playedAt,       // 경기한 날짜와 시간
        int winnerPlayer,             // 승자: 1P, 2P, 무승부(0)
        String winnerColor,           // 승리한 돌 색: BLACK, WHITE; 무승부는 null
        int durationSeconds,          // 경기 시간(초)
        int moveCount                 // 놓은 돌의 수
) {
}
