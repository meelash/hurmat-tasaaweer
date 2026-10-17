# Fedora package: the GNOME extension, the hurmatd detector as a user
# service, the models, and a private copy of ncnn's Python module (not
# packaged in Fedora). Build with packaging/fedora/build.sh.

%global debug_package %{nil}
%global source_date_epoch_from_changelog 0
%global appdir %{_libdir}/%{name}
%global uuid hurmat-tasaaweer@hurmat
%global ncnn_version 1.0.20260526
# The private ncnn bundles its own libgomp; keep it out of RPM's dependency lists.
%global __requires_exclude_from ^%{appdir}/vendor/.*$
%global __provides_exclude_from ^%{appdir}/vendor/.*$

Name:           hurmat-tasaaweer
Version:        %{?ver}%{!?ver:0.1.0}
Release:        1%{?dist}
Summary:        Blurs pictures of people and animals everywhere on the GNOME desktop
License:        AGPL-3.0-only AND BSD-3-Clause
URL:            https://github.com/meelash/hurmat-tasaaweer
Source0:        %{name}-%{version}.tar.gz
Source1:        %{name}-models.tar.gz
Source2:        ncnn-%{ncnn_version}-cp%{python3_version_nodots}-cp%{python3_version_nodots}-manylinux_2_24_x86_64.manylinux_2_28_x86_64.whl
ExclusiveArch:  x86_64

BuildRequires:  python3-devel
BuildRequires:  systemd-rpm-macros
Requires:       python(abi) = %{python3_version}
Requires:       python3-gobject
Requires:       python3-numpy
Requires:       gnome-shell >= 46
Requires:       gstreamer1-plugins-base
Requires:       gstreamer1-plugins-good
Requires:       pipewire-gstreamer
# ncnn loads Vulkan at run time for the GPU; it falls back to the CPU without it.
Recommends:     vulkan-loader

%description
Blurs pictures of living beings (people and animals) in every window, to
help guard the gaze. A GNOME Shell extension draws the blur; the hurmatd
detector, a user service, records each window through GNOME's screen
casting and finds figures with YOLO11 models on ncnn. Everything runs
locally. Needs GNOME on Wayland.

%prep
%autosetup -n %{name}-%{version}
mkdir models && tar -xzf %{SOURCE1} -C models

%build
sed 's|@APPDIR@|%{appdir}|g; s|@MODELS@|%{_datadir}/%{name}/models|g' \
    packaging/fedora/hurmatd.in > hurmatd

%install
mkdir -p %{buildroot}%{appdir}/vendor
cp -r hurmat %{buildroot}%{appdir}/
rm -rf %{buildroot}%{appdir}/hurmat/desktop
%{python3} -m zipfile -e %{SOURCE2} %{buildroot}%{appdir}/vendor/
rm -rf %{buildroot}%{appdir}/vendor/ncnn/model_zoo
%py_byte_compile %{python3} %{buildroot}%{appdir}

mkdir -p %{buildroot}%{_datadir}/%{name}
cp -r models %{buildroot}%{_datadir}/%{name}/
mkdir -p %{buildroot}%{_datadir}/gnome-shell/extensions
cp -r extension/%{uuid} %{buildroot}%{_datadir}/gnome-shell/extensions/

install -Dm755 hurmatd %{buildroot}%{_bindir}/hurmatd
install -Dm644 packaging/fedora/hurmatd.service %{buildroot}%{_userunitdir}/hurmatd.service
install -Dm644 packaging/fedora/90-hurmat-tasaaweer.preset %{buildroot}%{_userpresetdir}/90-hurmat-tasaaweer.preset

%post
%systemd_user_post hurmatd.service

%preun
%systemd_user_preun hurmatd.service

%postun
%systemd_user_postun_with_restart hurmatd.service

%files
%license LICENSE NOTICE.md
%doc README.md
%{_bindir}/hurmatd
%{appdir}
%{_datadir}/%{name}
%{_datadir}/gnome-shell/extensions/%{uuid}
%{_userunitdir}/hurmatd.service
%{_userpresetdir}/90-hurmat-tasaaweer.preset
