#!/bin/sh
# Десктоп: FreeBSD (JDK из pkg, build-tools через linuxulator) или Linux (всё нативно).
# Докачивает что может, на невозможном падает с подсказкой. Потом собирает.
set -eu

HERE=$(cd "$(dirname "$0")" && pwd)
. "$HERE/tools/fetch.sh"

OS=$(uname -s)
case "$OS" in
FreeBSD | Linux) ;;
*) die "неизвестная ОС: $OS (поддерживаются FreeBSD и Linux)" ;;
esac

TOOLS=${TOOLS:-$HOME/android-tools}
SDK=${SDK:-$HOME/android-sdk}
BTV=${BTV:-34.0.0}
PLAT=${PLAT:-19}
AJAR=${AJAR:-$TOOLS/android-4.4.2/android.jar}
R8=${R8:-$TOOLS/r8lib.jar}

case "$OS" in
FreeBSD)
	JAVA_HOME=${JAVA_HOME:-/usr/local/openjdk17}
	JDK_HINT="doas pkg install openjdk17"
	AAPT2_HINT="Linuxulator: doas sysrc linux_enable=YES; doas service linux start; doas pkg install linux_base-rl9"
	;;
Linux)
	# JAVA_HOME не задан - берём JDK, на который указывает javac в PATH
	if [ -z "${JAVA_HOME:-}" ] && command -v javac >/dev/null 2>&1; then
		JAVA_HOME=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
	fi
	JDK_HINT="Debian/Ubuntu: sudo apt install openjdk-17-jdk; Fedora: sudo dnf install java-17-openjdk-devel; Arch: sudo pacman -S jdk17-openjdk. Или задай JAVA_HOME="
	AAPT2_HINT="build-tools Google - это x86_64 glibc. На ARM и musl (Alpine) они не запустятся. Свой aapt2 можно задать через AAPT2="
	;;
esac
# install: adb install без выбора устройства. -r нужен, чтобы обновлять уже
# установленный ojhub-dalvik (без него adb падает с ALREADY_EXISTS)
INSTALL=${INSTALL:-adb install -r}
export TOOLS SDK BTV PLAT JAVA_HOME AJAR R8 INSTALL

# Невозможное: падаем с командой
[ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ] \
	|| die "нет JDK (JAVA_HOME=${JAVA_HOME:-пусто}). $JDK_HINT"

if [ "${1:-}" = install ]; then
	command -v "${INSTALL%% *}" >/dev/null 2>&1 \
		|| die "нет ${INSTALL%% *}. FreeBSD: doas pkg install android-tools-adb; Debian/Ubuntu: sudo apt install adb"
fi

# Возможное: докачиваем
ensure_buildtools
ensure_ajar
ensure_r8

# На FreeBSD aapt2 запустится только под linuxulator, на Linux - сразу
"$SDK/build-tools/$BTV/aapt2" version >/dev/null 2>&1 \
	|| die "aapt2 не запускается. $AAPT2_HINT"

exec sh "$HERE/build.sh" "$@"
