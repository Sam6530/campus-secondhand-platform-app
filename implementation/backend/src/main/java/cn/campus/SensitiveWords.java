package cn.campus;

import java.text.Normalizer;
import java.util.List;

final class SensitiveWords {
    static String normalize(String content) {
        String normalized = Normalizer.normalize(content, Normalizer.Form.NFKC)
                .replaceAll("[\\p{Z}\\p{P}\\p{C}\\s]", "");
        return normalized;
    }

    static List<String> find(Store db, String content) {
        String normalized = normalize(content);
        return db.list("select term from sensitive_terms order by term", Store.p()).stream()
                .map(row -> MarketService.s(row, "term")).filter(normalized::contains).toList();
    }

    static String validate(Store db, String content) {
        var matches = find(db, content);
        if (!matches.isEmpty())
            throw new ApiError("请修改敏感词：" + String.join("、", matches));
        return content;
    }
}
