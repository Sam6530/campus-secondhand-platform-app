package cn.campus;

import java.text.Normalizer;
import java.util.List;

final class SensitiveWords {
    private static final List<String> TERMS = List.of("代考", "替考", "考试答案", "刷单返利",
            "校园贷", "裸贷", "高利贷", "出售银行卡", "出售身份证", "网络赌博", "毒品", "枪支");

    static List<String> find(String content) {
        String normalized = Normalizer.normalize(content, Normalizer.Form.NFKC)
                .replaceAll("[\\p{Z}\\p{P}\\p{C}\\s]", "");
        return TERMS.stream().filter(normalized::contains).toList();
    }

    static String validate(String content) {
        var matches = find(content);
        if (!matches.isEmpty())
            throw new ApiError("请修改敏感词：" + String.join("、", matches));
        return content;
    }
}
