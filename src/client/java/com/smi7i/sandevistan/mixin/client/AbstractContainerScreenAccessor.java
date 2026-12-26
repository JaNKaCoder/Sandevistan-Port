package com.smi7i.sandevistan.mixin.client;

/** Duck interface implemented onto {@code AbstractContainerScreen} by {@link AbstractContainerScreenMixin}. */
public interface AbstractContainerScreenAccessor {
   int sandevistan$getLeftPos();

   int sandevistan$getTopPos();

   int sandevistan$getImageWidth();

   int sandevistan$getImageHeight();
}
