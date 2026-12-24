package cn.campus;

import static cn.campus.Store.p;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

/**
 * 举报、物品咨询与订单会话、站内通知。会话不改变交易状态。
 *
 * MarketService 可能被 Spring 以 CGLIB 代理注入（例如代理其 public 业务方法），此时注入对象是代理壳：
 * 对它的字段直接访问读到的是代理壳中未初始化的 null 字段。因此这里只经 getter 调用通知补投，
 * 不经 service 字段直接访问任何成员，NotificationDelivery 本身也以构造注入获得。
 */
@RestController
@RequestMapping("/api")
public class CommunityController {
    final MarketService service;
    final NotificationDelivery notices;
    final SessionSupport session;
    final Store db;

    CommunityController(MarketService service, NotificationDelivery notices, SessionSupport session, Store db) {
        this.service = service;
        this.notices = notices;
        this.session = session;
        this.db = db;
    }

    @GetMapping("/reports")
    Object reports(HttpServletRequest r) {
        return service.reports(session.uid(r));
    }

    @PostMapping("/reports")
    Object report(@RequestBody Map<String, Object> b, HttpServletRequest r) {
        service.report(session.uid(r), b);
        return p("ok", true);
    }

    @GetMapping("/messages")
    Object messages(@RequestParam String type, @RequestParam String object,
            @RequestParam(defaultValue = "") String peer, HttpServletRequest r) {
        return service.messages(session.uid(r), type, object, peer);
    }

    /** 会话上下文 {messages,readOnly}：终态订单返回 readOnly=true，发送仍由服务端拒绝。 */
    @GetMapping("/messages/context")
    Object context(@RequestParam String type, @RequestParam String object,
            @RequestParam(defaultValue = "") String peer, HttpServletRequest r) {
        return service.context(session.uid(r), type, object, peer);
    }

    @PostMapping("/messages")
    Object message(@RequestParam String type, @RequestParam String object, @RequestParam(defaultValue = "") String peer,
            @RequestBody Map<String, Object> b, HttpServletRequest r) {
        service.message(session.uid(r), type, object, peer, b);
        return p("ok", true);
    }

    @GetMapping("/inbox")
    Object inbox(HttpServletRequest r) {
        return service.inbox(session.uid(r));
    }

    @GetMapping("/notifications/item-page/{id}")
    Object itemPage(@PathVariable String id, HttpServletRequest r) {
        return db.one("select count(*) as prior_count from items i join items target on target.id=#{p.id} "
                + "where target.seller_id=#{p.u} and i.seller_id=target.seller_id "
                + "and (i.created_at>target.created_at or (i.created_at=target.created_at and i.id>target.id))",
                p("u", session.uid(r), "id", id));
    }

    @PostMapping("/notifications/{id}/read")
    Object read(@PathVariable String id, HttpServletRequest r) {
        db.exec("update notifications set seen=1 where user_id=#{p.u} and id=#{p.id}",
                p("u", session.uid(r), "id", id));
        return p("ok", true);
    }

    @PostMapping("/sensitive/terms")
    Object term(@RequestBody Map<String,Object> body, HttpServletRequest r) {
        service.admin(session.uid(r));
        String term = SensitiveWords.normalize(MarketService.text(body, "term", 60));
        MarketService.require(!term.isBlank() && term.length() <= 60, "请输入有效词条。");
        if (Boolean.TRUE.equals(body.get("remove")))
            db.exec("delete from sensitive_terms where term=#{p.t}", p("t", term));
        else
            try {
                db.exec("insert into sensitive_terms(term) values(#{p.t})", p("t", term));
            } catch (org.springframework.dao.DuplicateKeyException e) {
                throw new ApiError("词条已存在。");
            }
        return p("ok", true);
    }

    @PostMapping("/credits/demo")
    Object recharge(@RequestBody Map<String,Object> body, HttpServletRequest r) {
        String uid = session.uid(r);
        String amount = MarketService.s(body,"amount");
        MarketService.require(amount.matches("[1-9][0-9]{0,5}([.][0-9]{1,2})?|0[.](0[1-9]|[1-9][0-9]?)"), "请输入 0.01 至 999999.99 积分。");
        MarketService.require(db.exec("update accounts set points=points+#{p.amount} where id=#{p.u} and restricted=0",
                p("amount", new java.math.BigDecimal(amount), "u", uid))==1, "账户受限，无法充值。");
        return p("ok", true);
    }

    @PostMapping("/sensitive/check")
    Object check(@RequestBody Map<String,Object> body, HttpServletRequest r) {
        service.admin(session.uid(r));
        return p("matches", SensitiveWords.find(db, MarketService.text(body, "content", 6000)));
    }

    @GetMapping("/notifications")
    Object notifications(HttpServletRequest r) {
        String uid = session.uid(r);
        // 独立服务模式只读取收件箱，不等待投递。
        // 经构造注入的 NotificationDelivery 调用（不经 MarketService 代理壳字段，也不被空指针悄悄跳过）。
        if (!notices.external()) try {
            notices.deliverPending();
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger(CommunityController.class).warn("补投通知失败：{}", e.getMessage());
        }
        return db.list("select n.*,o.target from notifications n left join notification_outbox o on o.id=n.id and o.user_id=n.user_id where n.user_id=#{p.u} order by n.created_at desc limit 100",
                p("u", uid));
    }
}
