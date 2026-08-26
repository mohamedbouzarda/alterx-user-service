package org.dxc.userservice.config;

import org.dxc.userservice.seedwork.application.ports.in.IBulkCommandHandler;
import org.dxc.userservice.seedwork.application.ports.in.IEventDrivenHandler;
import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;
import org.dxc.userservice.seedwork.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

@Configuration
@ComponentScan(
        basePackages = "org.dxc.userservice",
        useDefaultFilters = false,
        includeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {
                        IVoidCommandHandler.class,
                        IReturnCommandHandler.class,
                        IQueryHandler.class,
                        IBulkCommandHandler.class,              // registered as bean, NOT transaction-wrapped
                        IEventDrivenHandler.class               // registered as bean, NOT transaction-wrapped
                }
        )
)
public class ApplicationLayerScannerConfig {
}
