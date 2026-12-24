-- Books: original file, extracted pages, processing status.
-- Rename to V1__books.sql if this is your first Flyway migration.

CREATE TABLE book (
                      id           uuid PRIMARY KEY,
                      owner_id     text        NOT NULL,              -- Keycloak "sub"
                      title        text        NOT NULL,
                      file_name    text        NOT NULL,
                      content_type text,
                      size_bytes   bigint      NOT NULL,
                      sha256       text        NOT NULL,
                      status       text        NOT NULL,              -- UPLOADED, PROCESSING, READY, FAILED
                      error        text,
                      page_count   int,
                      chunk_count  int,
                      created_at   timestamptz NOT NULL DEFAULT now(),
                      updated_at   timestamptz NOT NULL DEFAULT now(),
                      UNIQUE (owner_id, sha256)                       -- same user can't upload the same file twice
);
CREATE INDEX book_owner_created_idx ON book (owner_id, created_at DESC);
CREATE INDEX book_uploaded_idx      ON book (created_at) WHERE status = 'UPLOADED';

-- The original file, kept so a book can be re-processed without re-uploading.
CREATE TABLE book_file (
                           book_id uuid PRIMARY KEY REFERENCES book(id) ON DELETE CASCADE,
                           data    bytea NOT NULL
);

-- Extracted text, one row per page.
-- page is 1-based for PDFs; 0 for formats without pages (EPUB, TXT, ...).
CREATE TABLE book_page (
                           book_id uuid NOT NULL REFERENCES book(id) ON DELETE CASCADE,
                           page    int  NOT NULL,
                           text    text NOT NULL,
                           PRIMARY KEY (book_id, page)
);
