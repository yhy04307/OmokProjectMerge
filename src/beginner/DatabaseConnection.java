package beginner;

// JDBC에서 DB 연결과 연결 오류를 다루기 위한 클래스들
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    // MySQL 서버 주소, 포트(기본값 3306), 데이터베이스 이름
    private static final String URL =
            "jdbc:mysql://localhost:3306/omok_history";

    // DB 연결을 만들어 반환한다.
    public static Connection getConnection() throws SQLException {

        // DB 사용자 이름과 비밀번호는 환경 변수에서 읽는다.
        // 코드에 비밀번호를 직접 적지 않으면 GitHub에 비밀번호가 올라갈 위험을 줄일 수 있다.
        String user = System.getenv("OMOK_DB_USER");
        String password = System.getenv("OMOK_DB_PASSWORD");

        // 둘 중 하나라도 설정되지 않았다면 연결하지 않고 원인을 알려준다.
        if (user == null || password == null) {
            throw new IllegalStateException(
                    "OMOK_DB_USER와 OMOK_DB_PASSWORD 환경 변수를 설정해야 합니다."
            );
        }

        // MySQL에 연결하고, 성공하면 연결 객체를 반환한다.
        // 접속 실패 시 SQLException이 발생한다.
        return DriverManager.getConnection(URL, user, password);
    }
}