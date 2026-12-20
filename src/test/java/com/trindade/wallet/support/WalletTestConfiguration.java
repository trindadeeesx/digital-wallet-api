package com.trindade.wallet.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

@TestConfiguration(proxyBeanMethods = false)
@Import(WalletFixture.class)
public class WalletTestConfiguration {
}
