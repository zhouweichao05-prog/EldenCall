#!/bin/bash
# ================================================================
# EldenCall - Whisper 模型下载脚本
# ================================================================
# 用法：bash download-model.sh [模型名称]
# 示例：bash download-model.sh base
# 可选模型：tiny | base | small | medium | large-v3
# ================================================================

MODEL_NAME="${1:-base}"
MODEL_DIR="models"
BASE_URL="https://huggingface.co/ggerganov/whisper.cpp/resolve/main"

declare -A MODEL_FILES=(
    ["tiny"]="ggml-tiny.bin"
    ["base"]="ggml-base.bin"
    ["small"]="ggml-small.bin"
    ["medium"]="ggml-medium.bin"
    ["large-v3"]="ggml-large-v3.bin"
)

declare -A MODEL_SIZES=(
    ["tiny"]="~75MB"
    ["base"]="~142MB"
    ["small"]="~466MB"
    ["medium"]="~1.5GB"
    ["large-v3"]="~3.1GB"
)

if [[ -z "${MODEL_FILES[$MODEL_NAME]}" ]]; then
    echo "错误：未知模型名称「$MODEL_NAME」"
    echo "可用模型：tiny | base | small | medium | large-v3"
    exit 1
fi

FILE_NAME="${MODEL_FILES[$MODEL_NAME]}"
FILE_SIZE="${MODEL_SIZES[$MODEL_NAME]}"
DOWNLOAD_URL="$BASE_URL/$FILE_NAME"
OUTPUT_PATH="$MODEL_DIR/$FILE_NAME"

echo "========================================================"
echo "  EldenCall - Whisper 模型下载"
echo "========================================================"
echo "  模型：$MODEL_NAME ($FILE_SIZE)"
echo "  目标：$OUTPUT_PATH"
echo "========================================================"

mkdir -p "$MODEL_DIR"

if [[ -f "$OUTPUT_PATH" ]]; then
    echo "  [!] 模型文件已存在，跳过下载。"
    echo "  如需重新下载，请先删除：$OUTPUT_PATH"
    exit 0
fi

echo "  正在下载..."
if command -v curl &> /dev/null; then
    curl -L --progress-bar -o "$OUTPUT_PATH" "$DOWNLOAD_URL"
elif command -v wget &> /dev/null; then
    wget -q --show-progress -O "$OUTPUT_PATH" "$DOWNLOAD_URL"
else
    echo "  错误：未找到 curl 或 wget，请手动下载："
    echo "  $DOWNLOAD_URL"
    exit 1
fi

if [[ $? -eq 0 ]]; then
    echo ""
    echo "  [✓] 下载完成：$OUTPUT_PATH"
    echo "  现在可以运行：mvn spring-boot:run"
else
    echo ""
    echo "  [✗] 下载失败，请检查网络连接或手动下载。"
    rm -f "$OUTPUT_PATH"
    exit 1
fi
