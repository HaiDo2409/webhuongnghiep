CREATE TABLE pdf_documents (
 id uuid PRIMARY KEY, uploaded_by uuid NOT NULL REFERENCES app_users(id),
 name varchar(255) NOT NULL, size integer NOT NULL CHECK(size>0 AND size<=10485760),
 content bytea NOT NULL CHECK(octet_length(content)=size),
 ever_attached boolean NOT NULL DEFAULT false, created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE news_documents(post_id uuid NOT NULL REFERENCES news_posts(id) ON DELETE CASCADE,document_id uuid NOT NULL REFERENCES pdf_documents(id),sort_order integer NOT NULL,PRIMARY KEY(post_id,document_id));
CREATE TABLE learning_documents(item_id uuid NOT NULL REFERENCES learning_resources(id) ON DELETE CASCADE,document_id uuid NOT NULL REFERENCES pdf_documents(id),sort_order integer NOT NULL,PRIMARY KEY(item_id,document_id));
CREATE INDEX news_documents_file ON news_documents(document_id);
CREATE INDEX learning_documents_file ON learning_documents(document_id);
ALTER TABLE news_posts DROP CONSTRAINT news_posts_kind_check;
ALTER TABLE news_posts ADD CONSTRAINT news_posts_kind_check CHECK(kind IN ('ARTICLE','VIDEO','DOCUMENT'));
