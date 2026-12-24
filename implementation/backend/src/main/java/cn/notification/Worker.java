package cn.notification;

import cn.campus.NotificationDelivery;
import cn.campus.SqlMapper;
import cn.campus.Store;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** 独立进程仅装配数据访问与投递组件，不启动 HTTP、建表或初始化账号。 */
@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration
@EnableScheduling
@MapperScan(basePackageClasses = SqlMapper.class, annotationClass = Mapper.class)
@Import({Store.class, NotificationDelivery.class})
public class Worker {
    private static final Logger log = LoggerFactory.getLogger(Worker.class);
    private final NotificationDelivery delivery;
    private boolean unavailable;

    public Worker(NotificationDelivery delivery) {
        this.delivery = delivery;
    }

    @Scheduled(fixedDelayString = "${NOTIFICATION_POLL_MS:2000}")
    public void poll() {
        try {
            delivery.deliverPending();
            if (unavailable) log.info("通知队列已恢复");
            unavailable = false;
        } catch (RuntimeException ex) {
            if (!unavailable) log.warn("通知队列暂不可用，将继续重试", ex);
            unavailable = true;
        }
    }
}
