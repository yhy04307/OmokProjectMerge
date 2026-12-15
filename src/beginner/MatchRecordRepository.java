package beginner;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MatchRecordRepository {

    // 한 판의 결과를 DB의 match_records 테이블에 저장한다.
    public void save(
            int winnerPlayer,      // 승자: 1은 1P, 2는 2P, 0은 무승부
            String winnerColor,    // 승리한 돌 색: "BLACK", "WHITE"; 무승부는 null
            int durationSeconds,   // 게임에 걸린 시간(초)
            int moveCount          // 게임에서 둔 수
    ) throws SQLException {

        // 물음표(?)는 아래에서 실제 값으로 채운다.
        // played_at은 DB의 기본값이 자동으로 들어가므로 저장 목록에서 제외했다.
        String sql = """
                INSERT INTO match_records
                    (winner_player, winner_color, duration_seconds, move_count)
                VALUES (?, ?, ?, ?)
                """;

        // 연결과 SQL 실행 도구를 사용한다.
        // try가 끝나면 둘 다 자동으로 닫힌다.
        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            // 첫 번째 ?에 승자 번호를 넣는다.
            statement.setInt(1, winnerPlayer);

            // 두 번째 ?에 돌 색을 넣는다.
            // 무승부처럼 색이 없으면 SQL의 NULL로 저장한다.
            if (winnerColor == null) {
                statement.setNull(2, Types.VARCHAR);
            } else {
                statement.setString(2, winnerColor);
            }

            // 세 번째와 네 번째 ?에 시간과 수를 넣는다.
            statement.setInt(3, durationSeconds);
            statement.setInt(4, moveCount);

            // INSERT 문을 실행해 DB에 결과를 저장한다.
            statement.executeUpdate();
        }
    }

    // DB에서 최근 경기 기록을 limit개만큼 읽어온다.
    public List<MatchRecord> findRecent(int limit) throws SQLException {
        String sql = """
                SELECT match_id, played_at, winner_player, winner_color,
                       duration_seconds, move_count
                FROM match_records
                ORDER BY played_at DESC, match_id DESC
                LIMIT ?
                """;

        // 조회한 기록들을 담을 목록이다.
        List<MatchRecord> records = new ArrayList<>();

        // DB 연결과 SQL 문을 사용한다.
        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            // LIMIT의 ? 자리에 가져올 기록 개수를 넣는다.
            statement.setInt(1, limit);

            // SELECT 결과를 한 행씩 읽는다.
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    // 현재 행의 DB 값을 MatchRecord 객체로 바꿔 목록에 담는다.
                    records.add(new MatchRecord(
                            resultSet.getLong("match_id"),
                            resultSet.getTimestamp("played_at").toLocalDateTime(),
                            resultSet.getInt("winner_player"),
                            resultSet.getString("winner_color"),
                            resultSet.getInt("duration_seconds"),
                            resultSet.getInt("move_count")
                    ));
                }
            }
        }

        // 조회한 전적 목록을 호출한 쪽에 돌려준다.
        return records;
    }
}
