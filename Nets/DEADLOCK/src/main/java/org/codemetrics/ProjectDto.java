package com.bitbucket.parser.service;

import com.bitbucket.parser.dto.*;
import com.codemetrics.db.Database;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Сервис для сохранения данных в базу данных
 * Использует тот же подход с PreparedStatement, что и в вашем коде метрик
 */
public class DatabaseService {
    private final Database db;

    public DatabaseService(Database db) {
        this.db = db;
        createTablesIfNotExist();
    }

    /**
     * Создает таблицы если они не существуют
     */
    private void createTablesIfNotExist() {
        try {
            // Таблица проектов
            String projectsTable = """
                CREATE TABLE IF NOT EXISTS projects (
                    project_key VARCHAR(100) PRIMARY KEY,
                    name VARCHAR(200) NOT NULL,
                    full_name VARCHAR(300),
                    created_at TIMESTAMP,
                    updated_at TIMESTAMP,
                    last_fetched TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """;
            db.conn.prepareStatement(projectsTable).execute();

            // Таблица репозиториев
            String reposTable = """
                CREATE TABLE IF NOT EXISTS repositories (
                    id BIGSERIAL PRIMARY KEY,
                    project_key VARCHAR(100) REFERENCES projects(project_key),
                    name VARCHAR(200) NOT NULL,
                    default_branch VARCHAR(100),
                    description TEXT,
                    is_fork BOOLEAN,
                    updated_at TIMESTAMP,
                    UNIQUE(project_key, name)
                )
                """;
            db.conn.prepareStatement(reposTable).execute();

            // Таблица веток
            String branchesTable = """
                CREATE TABLE IF NOT EXISTS branches (
                    id BIGSERIAL PRIMARY KEY,
                    repo_id BIGINT REFERENCES repositories(id),
                    name VARCHAR(200) NOT NULL,
                    is_protected BOOLEAN,
                    last_commit_hash VARCHAR(100),
                    last_commit_date TIMESTAMP,
                    last_commit_author_email VARCHAR(200),
                    UNIQUE(repo_id, name)
                )
                """;
            db.conn.prepareStatement(branchesTable).execute();

            // Таблица коммитов
            String commitsTable = """
                CREATE TABLE IF NOT EXISTS commits (
                    commit_hash VARCHAR(100) PRIMARY KEY,
                    repo_id BIGINT REFERENCES repositories(id),
                    project_key VARCHAR(100),
                    author_email VARCHAR(200),
                    author_name VARCHAR(200),
                    created_at TIMESTAMP,
                    message TEXT
                )
                """;
            db.conn.prepareStatement(commitsTable).execute();

            // Таблица веток коммитов (many-to-many)
            String commitBranchesTable = """
                CREATE TABLE IF NOT EXISTS commit_branches (
                    commit_hash VARCHAR(100) REFERENCES commits(commit_hash),
                    branch_name VARCHAR(200),
                    PRIMARY KEY (commit_hash, branch_name)
                )
                """;
            db.conn.prepareStatement(commitBranchesTable).execute();

            // Таблица diff коммитов
            String commitDiffsTable = """
                CREATE TABLE IF NOT EXISTS commit_diffs (
                    id BIGSERIAL PRIMARY KEY,
                    commit_hash VARCHAR(100) REFERENCES commits(commit_hash),
                    content TEXT,
                    added_lines INTEGER,
                    deleted_lines INTEGER,
                    source_head_id VARCHAR(100)
                )
                """;
            db.conn.prepareStatement(commitDiffsTable).execute();

            // Таблицы для excluded_files и large_files
            String excludedFilesTable = """
                CREATE TABLE IF NOT EXISTS commit_excluded_files (
                    commit_diff_id BIGINT REFERENCES commit_diffs(id),
                    file_path VARCHAR(500)
                )
                """;
            db.conn.prepareStatement(excludedFilesTable).execute();

            String largeFilesTable = """
                CREATE TABLE IF NOT EXISTS commit_large_files (
                    commit_diff_id BIGINT REFERENCES commit_diffs(id),
                    file_path VARCHAR(500)
                )
                """;
            db.conn.prepareStatement(largeFilesTable).execute();

            System.out.println("✅ Таблицы базы данных созданы/проверены");

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при создании таблиц: " + e.getMessage());
        }
    }

    /**
     * Сохраняет проект в базу данных
     */
    public void saveProject(ProjectDto project) {
        String sql = """
            INSERT INTO projects (project_key, name, full_name, created_at, updated_at, last_fetched)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (project_key) 
            DO UPDATE SET 
                name = EXCLUDED.name,
                full_name = EXCLUDED.full_name,
                updated_at = EXCLUDED.updated_at,
                last_fetched = EXCLUDED.last_fetched
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setString(1, project.getKey());
            stmt.setString(2, project.getName());
            stmt.setString(3, project.getFullName());
            stmt.setTimestamp(4, Timestamp.valueOf(project.getCreatedAt()));
            stmt.setTimestamp(5, Timestamp.valueOf(project.getUpdatedAt()));
            stmt.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));

            stmt.executeUpdate();
            System.out.println("💾 Сохранен проект: " + project.getKey());

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении проекта " + project.getKey() + ": " + e.getMessage());
        }
    }

    /**
     * Сохраняет репозиторий в базу данных
     */
    public Long saveRepository(RepositoryDto repo, String projectKey) {
        String sql = """
            INSERT INTO repositories (project_key, name, default_branch, description, is_fork, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (project_key, name) 
            DO UPDATE SET 
                default_branch = EXCLUDED.default_branch,
                description = EXCLUDED.description,
                is_fork = EXCLUDED.is_fork,
                updated_at = EXCLUDED.updated_at
            RETURNING id
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setString(1, projectKey);
            stmt.setString(2, repo.getName());
            stmt.setString(3, repo.getDefaultBranch());
            stmt.setString(4, repo.getDescription());
            stmt.setBoolean(5, repo.getIsFork() != null ? repo.getIsFork() : false);
            stmt.setTimestamp(6, Timestamp.valueOf(repo.getUpdatedAt()));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                Long repoId = rs.getLong(1);
                System.out.println("💾 Сохранен репозиторий: " + projectKey + "/" + repo.getName() + " (ID: " + repoId + ")");
                return repoId;
            }

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении репозитория " + projectKey + "/" + repo.getName() + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Сохраняет ветку в базу данных
     */
    public void saveBranch(BranchDto branch, Long repoId) {
        String sql = """
            INSERT INTO branches (repo_id, name, is_protected, last_commit_hash, last_commit_date, last_commit_author_email)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (repo_id, name) 
            DO UPDATE SET 
                is_protected = EXCLUDED.is_protected,
                last_commit_hash = EXCLUDED.last_commit_hash,
                last_commit_date = EXCLUDED.last_commit_date,
                last_commit_author_email = EXCLUDED.last_commit_author_email
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setLong(1, repoId);
            stmt.setString(2, branch.getName());
            stmt.setBoolean(3, branch.getIsProtected() != null ? branch.getIsProtected() : false);

            if (branch.getLastCommit() != null) {
                stmt.setString(4, branch.getLastCommit().getHash());
                stmt.setTimestamp(5, Timestamp.valueOf(branch.getLastCommit().getCreatedAt()));

                if (branch.getLastCommit().getAuthor() != null) {
                    stmt.setString(6, branch.getLastCommit().getAuthor().getEmail());
                } else {
                    stmt.setNull(6, Types.VARCHAR);
                }
            } else {
                stmt.setNull(4, Types.VARCHAR);
                stmt.setNull(5, Types.TIMESTAMP);
                stmt.setNull(6, Types.VARCHAR);
            }

            stmt.executeUpdate();

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении ветки " + branch.getName() + ": " + e.getMessage());
        }
    }

    /**
     * Сохраняет коммит в базу данных
     */
    public void saveCommit(CommitDto commit, Long repoId, String projectKey) {
        // Сохраняем основной коммит
        String commitSql = """
            INSERT INTO commits (commit_hash, repo_id, project_key, author_email, author_name, created_at, message)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (commit_hash) 
            DO UPDATE SET 
                author_email = EXCLUDED.author_email,
                author_name = EXCLUDED.author_name,
                message = EXCLUDED.message
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(commitSql)) {
            stmt.setString(1, commit.getHash());
            stmt.setLong(2, repoId);
            stmt.setString(3, projectKey);

            if (commit.getAuthor() != null) {
                stmt.setString(4, commit.getAuthor().getEmail());
                stmt.setString(5, commit.getAuthor().getName());
            } else {
                stmt.setNull(4, Types.VARCHAR);
                stmt.setNull(5, Types.VARCHAR);
            }

            stmt.setTimestamp(6, Timestamp.valueOf(commit.getCreatedAt()));
            stmt.setString(7, commit.getMessage());

            stmt.executeUpdate();

            // Сохраняем связи коммита с ветками
            if (commit.getBranchNames() != null && !commit.getBranchNames().isEmpty()) {
                saveCommitBranches(commit.getHash(), commit.getBranchNames());
            }

            System.out.println("💾 Сохранен коммит: " + commit.getHash().substring(0, 8));

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении коммита " + commit.getHash() + ": " + e.getMessage());
        }
    }

    /**
     * Сохраняет связи коммита с ветками
     */
    private void saveCommitBranches(String commitHash, List<String> branchNames) {
        String sql = "INSERT INTO commit_branches (commit_hash, branch_name) VALUES (?, ?) ON CONFLICT DO NOTHING";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            for (String branchName : branchNames) {
                stmt.setString(1, commitHash);
                stmt.setString(2, branchName);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении веток коммита: " + e.getMessage());
        }
    }

    /**
     * Сохраняет diff коммита в базу данных
     */
    public void saveCommitDiff(CommitDiffDto diff, String commitHash) {
        // Сначала сохраняем основной diff
        String diffSql = """
            INSERT INTO commit_diffs (commit_hash, content, added_lines, deleted_lines, source_head_id)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (commit_hash) 
            DO UPDATE SET 
                content = EXCLUDED.content,
                added_lines = EXCLUDED.added_lines,
                deleted_lines = EXCLUDED.deleted_lines,
                source_head_id = EXCLUDED.source_head_id
            RETURNING id
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(diffSql)) {
            stmt.setString(1, commitHash);
            stmt.setString(2, diff.getContent());

            // Парсим добавленные и удаленные строки из diff
            int[] lineStats = parseDiffLines(diff.getContent());
            stmt.setInt(3, lineStats[0]); // added_lines
            stmt.setInt(4, lineStats[1]); // deleted_lines

            stmt.setString(5, diff.getSourceHeadId());

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                Long diffId = rs.getLong(1);

                // Сохраняем excluded files
                if (diff.getExcludedFiles() != null) {
                    saveExcludedFiles(diffId, diff.getExcludedFiles());
                }

                // Сохраняем large files
                if (diff.getLargeFiles() != null) {
                    saveLargeFiles(diffId, diff.getLargeFiles());
                }
            }

            System.out.println("💾 Сохранен diff для коммита: " + commitHash.substring(0, 8));

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении diff для " + commitHash + ": " + e.getMessage());
        }
    }

    /**
     * Парсит diff и подсчитывает добавленные/удаленные строки
     */
    private int[] parseDiffLines(String diffContent) {
        if (diffContent == null) return new int[]{0, 0};

        int added = 0;
        int deleted = 0;

        String[] lines = diffContent.split("\n");
        for (String line : lines) {
            if (line.startsWith("+") && !line.startsWith("+++")) {
                added++;
            } else if (line.startsWith("-") && !line.startsWith("---")) {
                deleted++;
            }
        }

        return new int[]{added, deleted};
    }

    /**
     * Сохраняет excluded files
     */
    private void saveExcludedFiles(Long diffId, List<String> excludedFiles) {
        String sql = "INSERT INTO commit_excluded_files (commit_diff_id, file_path) VALUES (?, ?)";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            for (String filePath : excludedFiles) {
                stmt.setLong(1, diffId);
                stmt.setString(2, filePath);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении excluded files: " + e.getMessage());
        }
    }

    /**
     * Сохраняет large files
     */
    private void saveLargeFiles(Long diffId, List<String> largeFiles) {
        String sql = "INSERT INTO commit_large_files (commit_diff_id, file_path) VALUES (?, ?)";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            for (String filePath : largeFiles) {
                stmt.setLong(1, diffId);
                stmt.setString(2, filePath);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении large files: " + e.getMessage());
        }
    }

    /**
     * Получает дату последнего обновления для проекта
     */
    public LocalDateTime getLastFetched(String projectKey) {
        String sql = "SELECT last_fetched FROM projects WHERE project_key = ?";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setString(1, projectKey);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Timestamp timestamp = rs.getTimestamp("last_fetched");
                return timestamp != null ? timestamp.toLocalDateTime() : null;
            }
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при получении last_fetched для " + projectKey + ": " + e.getMessage());
        }
        return null;
    }
}package com.bitbucket.parser.service;

import com.bitbucket.parser.dto.*;
        import com.codemetrics.db.Database;
import java.sql.*;
        import java.time.LocalDateTime;
import java.util.List;

/**
 * Сервис для сохранения данных в базу данных
 * Использует тот же подход с PreparedStatement, что и в вашем коде метрик
 */
public class DatabaseService {
    private final Database db;

    public DatabaseService(Database db) {
        this.db = db;
        createTablesIfNotExist();
    }

    /**
     * Создает таблицы если они не существуют
     */
    private void createTablesIfNotExist() {
        try {
            // Таблица проектов
            String projectsTable = """
                CREATE TABLE IF NOT EXISTS projects (
                    project_key VARCHAR(100) PRIMARY KEY,
                    name VARCHAR(200) NOT NULL,
                    full_name VARCHAR(300),
                    created_at TIMESTAMP,
                    updated_at TIMESTAMP,
                    last_fetched TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """;
            db.conn.prepareStatement(projectsTable).execute();

            // Таблица репозиториев
            String reposTable = """
                CREATE TABLE IF NOT EXISTS repositories (
                    id BIGSERIAL PRIMARY KEY,
                    project_key VARCHAR(100) REFERENCES projects(project_key),
                    name VARCHAR(200) NOT NULL,
                    default_branch VARCHAR(100),
                    description TEXT,
                    is_fork BOOLEAN,
                    updated_at TIMESTAMP,
                    UNIQUE(project_key, name)
                )
                """;
            db.conn.prepareStatement(reposTable).execute();

            // Таблица веток
            String branchesTable = """
                CREATE TABLE IF NOT EXISTS branches (
                    id BIGSERIAL PRIMARY KEY,
                    repo_id BIGINT REFERENCES repositories(id),
                    name VARCHAR(200) NOT NULL,
                    is_protected BOOLEAN,
                    last_commit_hash VARCHAR(100),
                    last_commit_date TIMESTAMP,
                    last_commit_author_email VARCHAR(200),
                    UNIQUE(repo_id, name)
                )
                """;
            db.conn.prepareStatement(branchesTable).execute();

            // Таблица коммитов
            String commitsTable = """
                CREATE TABLE IF NOT EXISTS commits (
                    commit_hash VARCHAR(100) PRIMARY KEY,
                    repo_id BIGINT REFERENCES repositories(id),
                    project_key VARCHAR(100),
                    author_email VARCHAR(200),
                    author_name VARCHAR(200),
                    created_at TIMESTAMP,
                    message TEXT
                )
                """;
            db.conn.prepareStatement(commitsTable).execute();

            // Таблица веток коммитов (many-to-many)
            String commitBranchesTable = """
                CREATE TABLE IF NOT EXISTS commit_branches (
                    commit_hash VARCHAR(100) REFERENCES commits(commit_hash),
                    branch_name VARCHAR(200),
                    PRIMARY KEY (commit_hash, branch_name)
                )
                """;
            db.conn.prepareStatement(commitBranchesTable).execute();

            // Таблица diff коммитов
            String commitDiffsTable = """
                CREATE TABLE IF NOT EXISTS commit_diffs (
                    id BIGSERIAL PRIMARY KEY,
                    commit_hash VARCHAR(100) REFERENCES commits(commit_hash),
                    content TEXT,
                    added_lines INTEGER,
                    deleted_lines INTEGER,
                    source_head_id VARCHAR(100)
                )
                """;
            db.conn.prepareStatement(commitDiffsTable).execute();

            // Таблицы для excluded_files и large_files
            String excludedFilesTable = """
                CREATE TABLE IF NOT EXISTS commit_excluded_files (
                    commit_diff_id BIGINT REFERENCES commit_diffs(id),
                    file_path VARCHAR(500)
                )
                """;
            db.conn.prepareStatement(excludedFilesTable).execute();

            String largeFilesTable = """
                CREATE TABLE IF NOT EXISTS commit_large_files (
                    commit_diff_id BIGINT REFERENCES commit_diffs(id),
                    file_path VARCHAR(500)
                )
                """;
            db.conn.prepareStatement(largeFilesTable).execute();

            System.out.println("✅ Таблицы базы данных созданы/проверены");

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при создании таблиц: " + e.getMessage());
        }
    }

    /**
     * Сохраняет проект в базу данных
     */
    public void saveProject(ProjectDto project) {
        String sql = """
            INSERT INTO projects (project_key, name, full_name, created_at, updated_at, last_fetched)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (project_key) 
            DO UPDATE SET 
                name = EXCLUDED.name,
                full_name = EXCLUDED.full_name,
                updated_at = EXCLUDED.updated_at,
                last_fetched = EXCLUDED.last_fetched
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setString(1, project.getKey());
            stmt.setString(2, project.getName());
            stmt.setString(3, project.getFullName());
            stmt.setTimestamp(4, Timestamp.valueOf(project.getCreatedAt()));
            stmt.setTimestamp(5, Timestamp.valueOf(project.getUpdatedAt()));
            stmt.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));

            stmt.executeUpdate();
            System.out.println("💾 Сохранен проект: " + project.getKey());

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении проекта " + project.getKey() + ": " + e.getMessage());
        }
    }

    /**
     * Сохраняет репозиторий в базу данных
     */
    public Long saveRepository(RepositoryDto repo, String projectKey) {
        String sql = """
            INSERT INTO repositories (project_key, name, default_branch, description, is_fork, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (project_key, name) 
            DO UPDATE SET 
                default_branch = EXCLUDED.default_branch,
                description = EXCLUDED.description,
                is_fork = EXCLUDED.is_fork,
                updated_at = EXCLUDED.updated_at
            RETURNING id
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setString(1, projectKey);
            stmt.setString(2, repo.getName());
            stmt.setString(3, repo.getDefaultBranch());
            stmt.setString(4, repo.getDescription());
            stmt.setBoolean(5, repo.getIsFork() != null ? repo.getIsFork() : false);
            stmt.setTimestamp(6, Timestamp.valueOf(repo.getUpdatedAt()));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                Long repoId = rs.getLong(1);
                System.out.println("💾 Сохранен репозиторий: " + projectKey + "/" + repo.getName() + " (ID: " + repoId + ")");
                return repoId;
            }

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении репозитория " + projectKey + "/" + repo.getName() + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Сохраняет ветку в базу данных
     */
    public void saveBranch(BranchDto branch, Long repoId) {
        String sql = """
            INSERT INTO branches (repo_id, name, is_protected, last_commit_hash, last_commit_date, last_commit_author_email)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (repo_id, name) 
            DO UPDATE SET 
                is_protected = EXCLUDED.is_protected,
                last_commit_hash = EXCLUDED.last_commit_hash,
                last_commit_date = EXCLUDED.last_commit_date,
                last_commit_author_email = EXCLUDED.last_commit_author_email
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setLong(1, repoId);
            stmt.setString(2, branch.getName());
            stmt.setBoolean(3, branch.getIsProtected() != null ? branch.getIsProtected() : false);

            if (branch.getLastCommit() != null) {
                stmt.setString(4, branch.getLastCommit().getHash());
                stmt.setTimestamp(5, Timestamp.valueOf(branch.getLastCommit().getCreatedAt()));

                if (branch.getLastCommit().getAuthor() != null) {
                    stmt.setString(6, branch.getLastCommit().getAuthor().getEmail());
                } else {
                    stmt.setNull(6, Types.VARCHAR);
                }
            } else {
                stmt.setNull(4, Types.VARCHAR);
                stmt.setNull(5, Types.TIMESTAMP);
                stmt.setNull(6, Types.VARCHAR);
            }

            stmt.executeUpdate();

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении ветки " + branch.getName() + ": " + e.getMessage());
        }
    }

    /**
     * Сохраняет коммит в базу данных
     */
    public void saveCommit(CommitDto commit, Long repoId, String projectKey) {
        // Сохраняем основной коммит
        String commitSql = """
            INSERT INTO commits (commit_hash, repo_id, project_key, author_email, author_name, created_at, message)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (commit_hash) 
            DO UPDATE SET 
                author_email = EXCLUDED.author_email,
                author_name = EXCLUDED.author_name,
                message = EXCLUDED.message
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(commitSql)) {
            stmt.setString(1, commit.getHash());
            stmt.setLong(2, repoId);
            stmt.setString(3, projectKey);

            if (commit.getAuthor() != null) {
                stmt.setString(4, commit.getAuthor().getEmail());
                stmt.setString(5, commit.getAuthor().getName());
            } else {
                stmt.setNull(4, Types.VARCHAR);
                stmt.setNull(5, Types.VARCHAR);
            }

            stmt.setTimestamp(6, Timestamp.valueOf(commit.getCreatedAt()));
            stmt.setString(7, commit.getMessage());

            stmt.executeUpdate();

            // Сохраняем связи коммита с ветками
            if (commit.getBranchNames() != null && !commit.getBranchNames().isEmpty()) {
                saveCommitBranches(commit.getHash(), commit.getBranchNames());
            }

            System.out.println("💾 Сохранен коммит: " + commit.getHash().substring(0, 8));

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении коммита " + commit.getHash() + ": " + e.getMessage());
        }
    }

    /**
     * Сохраняет связи коммита с ветками
     */
    private void saveCommitBranches(String commitHash, List<String> branchNames) {
        String sql = "INSERT INTO commit_branches (commit_hash, branch_name) VALUES (?, ?) ON CONFLICT DO NOTHING";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            for (String branchName : branchNames) {
                stmt.setString(1, commitHash);
                stmt.setString(2, branchName);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении веток коммита: " + e.getMessage());
        }
    }

    /**
     * Сохраняет diff коммита в базу данных
     */
    public void saveCommitDiff(CommitDiffDto diff, String commitHash) {
        // Сначала сохраняем основной diff
        String diffSql = """
            INSERT INTO commit_diffs (commit_hash, content, added_lines, deleted_lines, source_head_id)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (commit_hash) 
            DO UPDATE SET 
                content = EXCLUDED.content,
                added_lines = EXCLUDED.added_lines,
                deleted_lines = EXCLUDED.deleted_lines,
                source_head_id = EXCLUDED.source_head_id
            RETURNING id
            """;

        try (PreparedStatement stmt = db.conn.prepareStatement(diffSql)) {
            stmt.setString(1, commitHash);
            stmt.setString(2, diff.getContent());

            // Парсим добавленные и удаленные строки из diff
            int[] lineStats = parseDiffLines(diff.getContent());
            stmt.setInt(3, lineStats[0]); // added_lines
            stmt.setInt(4, lineStats[1]); // deleted_lines

            stmt.setString(5, diff.getSourceHeadId());

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                Long diffId = rs.getLong(1);

                // Сохраняем excluded files
                if (diff.getExcludedFiles() != null) {
                    saveExcludedFiles(diffId, diff.getExcludedFiles());
                }

                // Сохраняем large files
                if (diff.getLargeFiles() != null) {
                    saveLargeFiles(diffId, diff.getLargeFiles());
                }
            }

            System.out.println("💾 Сохранен diff для коммита: " + commitHash.substring(0, 8));

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении diff для " + commitHash + ": " + e.getMessage());
        }
    }

    /**
     * Парсит diff и подсчитывает добавленные/удаленные строки
     */
    private int[] parseDiffLines(String diffContent) {
        if (diffContent == null) return new int[]{0, 0};

        int added = 0;
        int deleted = 0;

        String[] lines = diffContent.split("\n");
        for (String line : lines) {
            if (line.startsWith("+") && !line.startsWith("+++")) {
                added++;
            } else if (line.startsWith("-") && !line.startsWith("---")) {
                deleted++;
            }
        }

        return new int[]{added, deleted};
    }

    /**
     * Сохраняет excluded files
     */
    private void saveExcludedFiles(Long diffId, List<String> excludedFiles) {
        String sql = "INSERT INTO commit_excluded_files (commit_diff_id, file_path) VALUES (?, ?)";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            for (String filePath : excludedFiles) {
                stmt.setLong(1, diffId);
                stmt.setString(2, filePath);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении excluded files: " + e.getMessage());
        }
    }

    /**
     * Сохраняет large files
     */
    private void saveLargeFiles(Long diffId, List<String> largeFiles) {
        String sql = "INSERT INTO commit_large_files (commit_diff_id, file_path) VALUES (?, ?)";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            for (String filePath : largeFiles) {
                stmt.setLong(1, diffId);
                stmt.setString(2, filePath);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при сохранении large files: " + e.getMessage());
        }
    }

    /**
     * Получает дату последнего обновления для проекта
     */
    public LocalDateTime getLastFetched(String projectKey) {
        String sql = "SELECT last_fetched FROM projects WHERE project_key = ?";

        try (PreparedStatement stmt = db.conn.prepareStatement(sql)) {
            stmt.setString(1, projectKey);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Timestamp timestamp = rs.getTimestamp("last_fetched");
                return timestamp != null ? timestamp.toLocalDateTime() : null;
            }
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при получении last_fetched для " + projectKey + ": " + e.getMessage());
        }
        return null;
    }
}