package com.sophisticatedcells.util;

/** IO 端口的底层库存、侧面过滤视图和输入输出组合视图共享同一批输入槽。 */
public interface IOPortInput {
    void sophisticatedCells$setInputSlots(int count);
    int sophisticatedCells$inputSlots();
}
