package com.litongjava.tio.boot.admin.services;

import static org.junit.Assert.assertFalse;

import org.junit.Test;

import nexus.io.tio.boot.admin.services.AppUserGoogleService;

public class AppUserGoogleServiceTest {

  @Test
  public void rejectsMissingCodeBeforeCallingGoogle() {
    assertFalse(new AppUserGoogleService().login(" ", "https://example.org/callback").isOk());
  }
}
