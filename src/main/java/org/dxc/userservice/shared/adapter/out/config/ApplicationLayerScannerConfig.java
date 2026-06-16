package org.dxc.userservice.shared.adapter.out.config;

import org.dxc.userservice.shared.application.ports.in.IBulkCommandHandler;
import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.shared.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

@Configuration
@ComponentScan(
        basePackages = "org.dxc.userservice",
        includeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {
                        IVoidCommandHandler.class,
                        IReturnCommandHandler.class,
                        IQueryHandler.class,
                        IBulkCommandHandler.class               // registered as bean, NOT transaction-wrapped
                }
        )
)
public class ApplicationLayerScannerConfig {
}