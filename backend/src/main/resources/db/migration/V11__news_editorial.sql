CREATE TABLE news_posts (
 id UUID PRIMARY KEY, title VARCHAR(240) NOT NULL, summary VARCHAR(1000) NOT NULL,
 body TEXT NOT NULL DEFAULT '', category VARCHAR(30) NOT NULL CHECK(category IN ('ADMISSIONS','SCHOLARSHIP','CAREER','EXPERIENCE','EVENT')),
 kind VARCHAR(10) NOT NULL CHECK(kind IN ('ARTICLE','VIDEO')),
 status VARCHAR(15) NOT NULL CHECK(status IN ('DRAFT','PUBLISHED','ARCHIVED')),
 original BOOLEAN NOT NULL DEFAULT FALSE, source_name VARCHAR(200) NOT NULL DEFAULT '', source_url VARCHAR(2000) NOT NULL DEFAULT '',
 image_url VARCHAR(2000) NOT NULL DEFAULT '', featured BOOLEAN NOT NULL DEFAULT FALSE,
 admission_year INTEGER CHECK(admission_year BETWEEN 2000 AND 2100), published_at TIMESTAMPTZ,
 deadline TIMESTAMPTZ, revision BIGINT NOT NULL DEFAULT 0,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), deleted_at TIMESTAMPTZ
);
CREATE INDEX news_publication_idx ON news_posts(status,published_at DESC,id) WHERE deleted_at IS NULL;
CREATE INDEX news_deadline_idx ON news_posts(deadline) WHERE status='PUBLISHED' AND deleted_at IS NULL;
CREATE TABLE news_schools(post_id UUID REFERENCES news_posts(id) ON DELETE CASCADE, school_id UUID REFERENCES schools(id) ON DELETE CASCADE, PRIMARY KEY(post_id,school_id));
CREATE TABLE news_programs(post_id UUID REFERENCES news_posts(id) ON DELETE CASCADE, program_id UUID REFERENCES programs(id) ON DELETE CASCADE, PRIMARY KEY(post_id,program_id));
CREATE TABLE news_tags(post_id UUID REFERENCES news_posts(id) ON DELETE CASCADE, tag_id UUID REFERENCES catalog_tags(id) ON DELETE CASCADE, PRIMARY KEY(post_id,tag_id));
CREATE INDEX news_schools_lookup ON news_schools(school_id,post_id);
CREATE INDEX news_programs_lookup ON news_programs(program_id,post_id);
CREATE INDEX news_tags_lookup ON news_tags(tag_id,post_id);

-- Editorial resource links, not copied articles; publication time is the website's curation date.
INSERT INTO news_posts(id,title,summary,body,category,kind,status,source_name,source_url,featured,admission_year,published_at) VALUES
 ('82451ccd-2bd1-4e27-a608-9211f19e09c1','Tìm hiểu thông tin tuyển sinh 2026 của Đại học Công nghệ – ĐHQGHN',
 'Trang tuyển sinh chính thức của UET công bố thông tin tuyển sinh năm 2026 và lưu ý khả năng cập nhật theo hướng dẫn của cơ quan quản lý.',
 'Mở bài gốc và các tài liệu đính kèm trên website tuyển sinh UET để kiểm tra nội dung, điều kiện và các điều chỉnh mới nhất. Ngày đăng tại đây là ngày website tổng hợp liên kết, không phải ngày ban hành văn bản.',
 'ADMISSIONS','ARTICLE','PUBLISHED','Đại học Công nghệ – ĐHQGHN','https://tuyensinh.uet.vnu.edu.vn/ban-nen-biet/thong-tin-tuyen-sinh-dai-hoc-chinh-quy-nam-2026/',true,2026,'2026-10-22T03:00:00Z'),
 ('16f8d7c5-62dd-4185-b488-0bde19fa1aae','Tham khảo phương án tuyển sinh dự kiến 2026 của Đại học Bách khoa Hà Nội',
 'Liên kết tới bài giới thiệu phương án dự kiến trên website chính thức HUST. Khi đăng ký xét tuyển, cần đối chiếu văn bản chính thức và các cập nhật của trường.',
 'Bài nguồn có tính chất phương án dự kiến. Hãy kiểm tra thông báo chính thức mới nhất của trường trước khi sử dụng các điều kiện hoặc chỉ tiêu để lập kế hoạch. Website này giới thiệu liên kết, không thay thế thông báo của trường.',
 'ADMISSIONS','ARTICLE','PUBLISHED','Đại học Bách khoa Hà Nội','https://www.hust.edu.vn/vi/tuyen-sinh/dai-hoc/thong-tin-tuyen-sinh-dai-hoc-nam-2026-651881.html',false,2026,'2026-10-22T02:00:00Z');
INSERT INTO news_schools SELECT '82451ccd-2bd1-4e27-a608-9211f19e09c1'::uuid,id FROM schools WHERE code='UET';
INSERT INTO news_schools SELECT '16f8d7c5-62dd-4185-b488-0bde19fa1aae'::uuid,id FROM schools WHERE code='HUST';
